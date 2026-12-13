@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package dev.viaggio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.*
import org.json.JSONObject

private fun Context.coverFile(id: String) = File(filesDir, "cover-$id.jpg")
fun Context.forgetCover(id: String) {
    tripPrefs.edit { remove("cover-$id"); remove("file-label-$id") }
    coverFile(id).delete()
}
private fun Context.storeCover(id: String, bitmap: Bitmap) {
    val part = File.createTempFile("postcard", ".tmp", filesDir)
    try {
        part.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it)) }
        check(part.renameTo(coverFile(id)))
    } finally { part.delete() }
}

private suspend fun Context.pickCover(uri: Uri): Bitmap = withContext(Dispatchers.IO) {
    // Decode at display dimensions. Only save the rendered image, without location metadata.
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val w = info.size.width
        val h = info.size.height
        val scale = maxOf(1f, w / 1536f, h / 1536f)
        decoder.setTargetSize(maxOf(1,(w / scale).toInt()), maxOf(1,(h / scale).toInt()))
    }
}

internal suspend fun requestCover(place: String): Bitmap = withContext(Dispatchers.IO) {
    val connection = URL("$cloudRoot/art").openConnection() as HttpURLConnection
    try {
        connection.instanceFollowRedirects = false
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.connectTimeout = 8000
        connection.readTimeout = 120000
        val data = JSONObject().put("place",place).toString().toByteArray()
        connection.setFixedLengthStreamingMode(data.size)
        connection.setRequestProperty("Content-Type","application/json")
        connection.outputStream.use { it.write(data) }
        if (connection.responseCode != 200) throw CloudFailure(connection.responseCode)
        check(connection.contentType?.startsWith("image/") == true)
        connection.inputStream.use { checkNotNull(BitmapFactory.decodeStream(it)) }
    } finally { connection.disconnect() }
}

// A different abstract horizon for each place. The fallback makes no geographic claims.
@Composable
private fun Horizon(name: String) {
    val seed = name.lowercase().hashCode()
    val scheme = MaterialTheme.colorScheme
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(scheme.primaryContainer)
        drawCircle(Color(0xFFFFBC44), h * .31f, Offset(w * (.25f + (seed and 15) / 32f), h * .42f))
        val inks = listOf(scheme.primary.copy(alpha=.46f),scheme.tertiary,scheme.primary,scheme.onPrimaryContainer)
        inks.forEachIndexed { n, ink ->
            val start = h * (.51f + n*.12f)
            val variation = ((seed ushr (n*5)) and 31) / 31f
            val band = Path().apply {
                moveTo(-1f,h)
                lineTo(-1f,start)
                cubicTo(w*.28f,start-h*variation*.65f,w*.62f,start+h*.48f,w+1,start-h*.23f)
                lineTo(w+1,h)
                close()
            }
            drawPath(band,ink)
        }
        val trail = Path().apply { moveTo(0f,h*.52f); quadraticTo(w*.35f,-h*.12f,w*.79f,h*.24f) }
        drawPath(trail,scheme.onPrimaryContainer,style=androidx.compose.ui.graphics.drawscope.Stroke(
            width=1.5.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(),5.dp.toPx()))))
        drawPath(Path().apply {
            moveTo(w*.85f,h*.28f);lineTo(w*.77f,h*.12f);lineTo(w*.793f,h*.237f)
            lineTo(w*.75f,h*.27f); close()
        },scheme.onPrimaryContainer)
    }
}

@Composable
fun DestinationThumbnail(plan: TravelPlan) {
    Box(Modifier.size(62.dp).clip(RoundedCornerShape(18.dp))) {
        Artwork(plan, interactive = false)
    }
}

@Composable
fun DestinationCover(plan: TravelPlan, style: Int) {
    Artwork(plan, style)
}

@Composable
private fun Artwork(plan: TravelPlan, style: Int = 0, interactive: Boolean = true) {
    val context = LocalContext.current
    val city = rememberDestinationName(plan.id)
    val lisbon = listOf("lisbon","lisboa").any { (city ?: plan.name).contains(it,ignoreCase=true) }
    val auto = if (lisbon) "Lisbon · ImageGen" else "Horizon"
    var cover by remember(plan.id, auto) { mutableStateOf(context.tripPrefs.getString("cover-${plan.id}", null) ?: auto) }
    var bitmap by remember(plan.id) { mutableStateOf<Bitmap?>(null) }
    var localLabel by remember(plan.id) { mutableStateOf(context.tripPrefs.getString("file-label-${plan.id}", null)) }
    var open by remember(plan.id) { mutableStateOf(false) }
    var place by remember(plan.id,city) { mutableStateOf(city ?: if (lisbon) "Lisbon, Portugal" else "") }
    var error by remember(plan.id) { mutableStateOf("") }
    var busy by remember(plan.id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(plan.id) {
        val cached = withContext(Dispatchers.IO) {
            val file = context.coverFile(plan.id)
            if(file.exists()) BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply {
                inSampleSize = if (interactive) 1 else 4
            }) else null
        }
        if (bitmap == null) bitmap = cached
    }
    fun select(label: String) {
        cover = label
        context.tripPrefs.edit { putString("cover-${plan.id}",label) }
        open = false
        error = ""
    }
    fun load(label: String, source: suspend () -> Bitmap) {
        busy = true
        error = ""
        scope.launch {
            try {
                val image = source()
                withContext(Dispatchers.IO) { context.storeCover(plan.id,image) }
                bitmap = image
                localLabel = label
                context.tripPrefs.edit { putString("file-label-${plan.id}", label) }
                select(label)
            } catch (cancel: CancellationException) { throw cancel }
            catch (e: CloudFailure) {
                error = when (e.code) {
                    429 -> "The print allowance is full. Try a saved print or choose a photo."
                    400 -> "Use a city and country name, without extra punctuation."
                    else -> "That print isn’t ready. Try again shortly."
                }
            } catch (_: Exception) { error = "Couldn’t load the cover. Your current one is unchanged." }
            finally { busy = false }
        }
    }
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) load("My photo") { context.pickCover(uri) }
    }
    val rounded = when(style/4){0 -> 30.dp; 1 -> 5.dp; else -> 17.dp}
    Box((if (interactive) Modifier.fillMaxWidth().aspectRatio(1.95f) else Modifier.fillMaxSize()).clip(RoundedCornerShape(if (interactive) rounded else 0.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Crossfade(cover, animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(), label = "Trip cover") { label ->
            val local = bitmap
            val print = when(label){
                "Lisbon · ImageGen" -> R.drawable.lisbon_openai
                "Lisbon · Nano Banana 3" -> R.drawable.lisbon_google
                else -> null
            }
            when {
                print != null -> Image(painterResource(print),label,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                label != "Horizon" && local != null -> {
                    val size = if (!interactive && label.startsWith("Print · ")) Modifier.requiredSize(104.dp)
                        else Modifier.fillMaxSize()
                    Image(local.asImageBitmap(), label, size, contentScale=ContentScale.Crop)
                }
                else -> Horizon(city ?: plan.name)
            }
        }
        if (interactive) FilledIconButton({ open = !open },Modifier.align(Alignment.BottomEnd).padding(10.dp).size(48.dp)) {
            Icon(Icons.Rounded.AddPhotoAlternate,"Change trip cover")
        }
    }
    if (!open || !interactive) return
    val focus = LocalFocusManager.current
    Column(Modifier.fillMaxWidth().padding(vertical=10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text("Trip cover",style=MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            val choices = if (lisbon) listOf("Horizon","Lisbon · ImageGen","Lisbon · Nano Banana 3") else listOf("Horizon")
            for (choice in choices + listOfNotNull(localLabel).filter { bitmap != null }) {
                FilterChip(cover == choice, { select(choice) },label={Text(choice)},enabled=!busy)
            }
            OutlinedButton({ picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },enabled=!busy) {
                Text("Choose a photo")
            }
        }
        OutlinedTextField(place,{ place=it.take(120) },Modifier.fillMaxWidth(),singleLine=true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            enabled=!busy,label={ Text("City and country") })
        Text("Only the place name goes to Viaggio. Prints are shared by place for 60 days. One custom cover is saved per trip. Photos stay on this device.",
            style = MaterialTheme.typography.bodyMedium)
        Button({ focus.clearFocus(); val name=place.trim(); load("Print · $name") { requestCover(name) } },
            enabled = !busy && place.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text(if(busy) "Getting artwork…" else "Get destination print")
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
    }
}
