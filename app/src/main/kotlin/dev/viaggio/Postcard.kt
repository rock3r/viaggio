package dev.viaggio

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Coastline = GenericShape { size, _ ->
    val (w, h) = size
    lineTo(w, 0f)
    lineTo(w, .82f * h)
    cubicTo(.63f * w, 1.33f * h, .38f * w, .57f * h, 0f, .95f * h)
    close()
}

// Only the destination and print are recorded, never the itinerary or sheet controls.
@Composable
internal fun Postcard(study: Study, trip: Trip? = null) {
    val destination = trip?.itinerary?.destination ?: "Tokyo"
    val art = trip?.itinerary?.art(trip.painter) ?: study.art
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var error by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.25f).drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
    }) {
        // Fixed print proportions, scaled to fit. Surrounding controls use the system text size.
        CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / 400f)) {
            val type = study.family == Family.Type
            val retro = study.family == Family.Retro
            val ink = study.colors.onSurface
            val accent = study.colors.primary
            Column(Modifier.fillMaxSize().background(study.colors.surface)) {
                if (!type) Image(
                    painterResource(art), "$destination · ${study.name}",
                    Modifier.fillMaxWidth().weight(1f).then(if (retro) Modifier else Modifier.clip(Coastline)),
                    contentScale = ContentScale.Crop,
                )
                Row(Modifier.fillMaxWidth().height(if (type) 108.dp else 92.dp)
                    .padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (retro || (type && study != Folio)) destination.uppercase() else destination,
                        Modifier.weight(1f).padding(end = 12.dp), maxLines = if (trip == null) 1 else 3,
                        autoSize = TextAutoSize.StepBased(11.sp, if (type) 93.sp else 70.sp),
                        style = TextStyle(
                            fontFamily = study.display, color = ink, fontWeight = FontWeight.Black,
                            fontStyle = if (study == Folio || study == Vector) FontStyle.Italic else FontStyle.Normal,
                            letterSpacing = (-1.5).sp,
                        ),
                    )
                    if (study.family == Family.Organic || trip != null) {
                        Box(Modifier.size(72.dp).background(accent, CircleShape).drawBehind {
                            drawCircle(study.colors.onPrimary, radius = size.width / 2f - 5.dp.toPx(),
                                style = Stroke(1.dp.toPx()))
                        }, contentAlignment = Alignment.Center) {
                            Icon(painterResource(R.drawable.flight_plane), null, Modifier.size(44.dp),
                                tint = study.colors.onPrimary)
                        }
                    } else Column(horizontalAlignment = Alignment.End) {
                        Text("JAPAN", color = accent, fontSize = 16.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
                        Text("35°41′ N   139°41′ E", color = ink, fontSize = 12.sp)
                        if (retro) Spacer(Modifier.padding(top = 6.dp).size(105.dp, 12.dp).drawBehind {
                            listOf(Color(0xFFEC4430), Color(0xFFFF902B), Color(0xFFFFDC77)).forEachIndexed { i, color ->
                                drawRect(color, Offset(0f, i * size.height / 3), Size(size.width, size.height / 3))
                            }
                        })
                    }
                }
                if (type) Image(painterResource(art), "$destination · ${study.name}",
                    Modifier.fillMaxWidth().weight(1f), contentScale = ContentScale.Crop)
            }
        }
    }
    Text("Only the destination artwork goes in the image. No dates or booking details.",
        style = MaterialTheme.typography.bodyMedium)
    if (error) Text("Couldn’t prepare the postcard. Check your storage and try again.", color = MaterialTheme.colorScheme.error)
    Button(onClick = {
        busy = true
        scope.launch {
            try {
                val bitmap = layer.toImageBitmap().asAndroidBitmap()
                val file = File(context.cacheDir, "postcards/${trip?.id ?: "Tokyo"}-${study.name}.png")
                withContext(Dispatchers.IO) {
                    file.parentFile!!.mkdirs()
                    file.outputStream().use { if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) throw IOException() }
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.postcards", file)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newUri(context.contentResolver, destination, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                error = false
                context.startActivity(Intent.createChooser(send, null))
            } catch (_: IOException) {
                error = true
            } finally {
                busy = false
            }
        }
    }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)) {
        Text(if (busy) "Preparing image…" else "Share postcard")
    }
}
