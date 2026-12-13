package dev.viaggio

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import android.os.SystemClock
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

private const val fileHint = "Share one calendar, email or text file at a time."
private const val grantHint = "Can’t open this file. Share it again with read access or paste the text."
private const val timeoutHint = "The file took too long to open. Try again or paste the details."

/** A null result is a request to read a shared stream on a worker. Never coerce links to text. */
fun Intent.inlineConfirmation(): Confirmation? {
    return try {
        if (action == Intent.ACTION_PROCESS_TEXT) {
            return prepareConfirmation(getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty())
        }
        if (action != Intent.ACTION_SEND) return Confirmation("", fileHint)
        val clip = clipData
        if (clip != null && clip.itemCount > 1) return Confirmation("", fileHint)
        val first = clip?.takeIf { it.itemCount == 1 }?.getItemAt(0)
        if (hasExtra(Intent.EXTRA_STREAM) || first?.uri != null) return null
        val plain = getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString() ?: first?.text?.toString()
        val html = getStringExtra(Intent.EXTRA_HTML_TEXT) ?: first?.htmlText
        val subject = getStringExtra(Intent.EXTRA_SUBJECT).orEmpty().take(500)
        val useHtml = !html.isNullOrBlank() && (plain.isNullOrBlank() || type == "text/html")
        if (useHtml) prepareConfirmation(html.orEmpty(), "text/html", subject)
        else prepareConfirmation(plain.orEmpty(), type ?: "text/plain", subject)
    } catch (_: Exception) {
        Confirmation("", manualHint)
    }
}

// A broken provider can block inside a Binder call. Bound outstanding reads, queue nothing
// and let the review UI time out even if a provider ignores interruption.
private val fileReaders = ThreadPoolExecutor(0, 2, 15, TimeUnit.SECONDS, SynchronousQueue())

suspend fun Context.readConfirmation(intent: Intent): Confirmation {
    intent.inlineConfirmation()?.let { return it }
    val app = applicationContext
    return withTimeoutOrNull(8_000L) {
        suspendCancellableCoroutine { continuation ->
            try {
                val task = fileReaders.submit {
                    val result = try {
                        app.readSharedFile(intent)
                    } catch (_: SecurityException) {
                        Confirmation("", grantHint)
                    } catch (_: Exception) {
                        Confirmation("", manualHint)
                    }
                    continuation.resume(result)
                }
                continuation.invokeOnCancellation { task.cancel(true) }
            } catch (_: RejectedExecutionException) {
                continuation.resume(Confirmation("", timeoutHint))
            }
        }
    } ?: Confirmation("", timeoutHint)
}

@Suppress("DEPRECATION")
private fun Context.readSharedFile(intent: Intent): Confirmation {
    val grant = Intent.FLAG_GRANT_READ_URI_PERMISSION
    if (intent.action != Intent.ACTION_SEND || intent.flags and grant == 0) return Confirmation("", grantHint)
    val clip = intent.clipData?.takeIf { it.itemCount == 1 }?.getItemAt(0)?.uri
    val stream = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
    if (stream != null && clip != null && stream != clip) return Confirmation("", fileHint)
    val uri = stream ?: clip ?: return Confirmation("", grantHint)
    val authority = uri.authority ?: return Confirmation("", grantHint)
    if (uri.scheme != ContentResolver.SCHEME_CONTENT || !Regex("""[A-Za-z0-9._-]+""").matches(authority) ||
        uri.encodedAuthority != authority || uri.fragment != null) return Confirmation("", grantHint)
    if (checkUriPermission(uri, Process.myPid(), Process.myUid(), grant) != PackageManager.PERMISSION_GRANTED) {
        return Confirmation("", grantHint)
    }
    val own = packageManager.getPackageInfo(packageName, PackageManager.GET_PROVIDERS).providers.orEmpty()
    if (own.any { provider -> provider.authority.split(';').any { it.equals(authority, true) } } ||
        packageManager.resolveContentProvider(authority, 0)?.applicationInfo?.uid == Process.myUid()) {
        return Confirmation("", grantHint)
    }
    val mime = intent.type?.substringBefore(';')?.lowercase() ?: return Confirmation("", fileHint)
    if (mime !in confirmationTypes) return Confirmation("", fileHint)
    val deadline = SystemClock.elapsedRealtime() + 7_000L
    val asset = contentResolver.openAssetFileDescriptor(uri, "r") ?: return Confirmation("", grantHint)
    asset.use {
        if (it.length > maxConfirmationBytes) return Confirmation("", sizeHint)
        val poll = StructPollfd().apply {
            fd = asset.fileDescriptor
            events = OsConstants.POLLIN.toShort()
        }
        val bytes = ByteArray(maxConfirmationBytes + 1)
        val count = asset.createInputStream().use { input ->
            var used = 0
            while (used < bytes.size) {
                val remaining = deadline - SystemClock.elapsedRealtime()
                if (remaining <= 0 || Thread.currentThread().isInterrupted) return Confirmation("", timeoutHint)
                if (Os.poll(arrayOf(poll), remaining.toInt()) == 0) return Confirmation("", timeoutHint)
                val n = input.read(bytes, used, bytes.size - used)
                if (n <= 0) break
                used += n
            }
            used
        }
        if (count > maxConfirmationBytes) return Confirmation("", sizeHint)
        return confirmationBytes(bytes.copyOf(count), mime)
    }
}
