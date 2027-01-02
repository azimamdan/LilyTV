package io.github.azimamdan.lilytv

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

sealed interface Picture {
    data class Icon(val app: String, val updated: Long) : Picture
    data class Wide(val address: String) : Picture
}

val App.icon get() = Picture.Icon(id, updated)
val Title.wide get() = picture?.let(Picture::Wide)

/** The place of one picture in memory. A place for each, so that a new picture draws only its own item again. */
class PicturePlace {
    var image by mutableStateOf<ImageBitmap?>(null)

    /** True if the picture did not load. */
    var isAbsent by mutableStateOf(false)
    var isLoading = false
}

/** The pictures of the home screen. [load] gives null for a picture that it cannot get. */
class Pictures(private val scope: CoroutineScope, private val load: suspend (Picture) -> ImageBitmap?) {
    private val places = mutableMapOf<Picture, PicturePlace>()

    @Synchronized
    operator fun get(picture: Picture): PicturePlace = places.getOrPut(picture) { PicturePlace() }

    /** Loads what is not here, tries again what failed, and drops all other pictures. */
    @Synchronized
    fun keep(pictures: List<Picture>) {
        places.keys.retainAll(pictures.toSet())
        for (picture in pictures) {
            val place = get(picture)
            if (place.image != null || place.isLoading) continue
            place.isLoading = true
            scope.launch {
                val image = load(picture)
                place.image = image
                place.isAbsent = image == null
                place.isLoading = false
            }
        }
    }
}

private const val DOWNLOAD_MAXIMUM = 10 * 1024 * 1024
private const val TIMEOUT = 10_000

/** Makes each picture as small as its place, with its round edge, so that the screen only has to copy it. */
class PictureLoader(context: Context, private val apps: InstalledApps) {
    private val packages = context.packageManager
    private val folder = File(context.filesDir, "pictures")
    private val density = context.resources.displayMetrics.density
    private val wide = Rect(0, 0, (144 * density).roundToInt(), (81 * density).roundToInt())
    private val icon = (44 * density).roundToInt()

    fun load(picture: Picture): ImageBitmap? = runCatching {
        when (picture) {
            is Picture.Icon -> loadIcon(picture.app)
            is Picture.Wide -> loadWide(picture.address)
        }?.copy(Bitmap.Config.HARDWARE, false)?.asImageBitmap()
    }.getOrNull()

    /** Deletes the saved pictures of titles that left the row. */
    fun deleteOthers(titles: List<Title>) {
        val names = titles.mapNotNull { it.picture }.map { fileOf(it).name }
        folder.listFiles()?.forEach { if (it.name !in names) it.delete() }
    }

    private fun loadIcon(app: String): Bitmap? {
        val entry = apps.startIcon(app)?.activityInfo ?: return null
        if (entry.iconResource == 0) return null
        return iconCircle(entry.loadIcon(packages), icon)
    }

    private fun loadWide(address: String): Bitmap? {
        val file = fileOf(address)
        val saved = BitmapFactory.decodeFile(file.path)
        if (saved != null) return saved.rounded(5 * density)
        val small = centreCrop(download(address) ?: return null, wide) ?: return null
        folder.mkdirs()
        val _ = runCatching { file.outputStream().use { small.compress(Bitmap.CompressFormat.JPEG, 90, it) } }
        return small.rounded(5 * density)
    }

    private fun fileOf(address: String): File {
        val hash = MessageDigest.getInstance("SHA-256").digest(address.toByteArray())
        return File(folder, hash.joinToString("") { "%02x".format(it) })
    }

    /** Only through HTTPS. Java does not follow a redirect from HTTPS to HTTP. */
    private fun download(address: String): ByteArray? {
        val connection = URL(address).openConnection() as? HttpsURLConnection ?: return null
        connection.connectTimeout = TIMEOUT
        connection.readTimeout = TIMEOUT
        return try {
            if (connection.responseCode == 200) connection.inputStream.use { it.readAtMost(DOWNLOAD_MAXIMUM) } else null
        } finally {
            connection.disconnect()
        }
    }
}

private fun InputStream.readAtMost(maximum: Int): ByteArray? {
    val result = ByteArrayOutputStream()
    val part = ByteArray(16 * 1024)
    while (true) {
        val count = read(part)
        if (count < 0) return result.toByteArray()
        if (result.size() + count > maximum) return null
        result.write(part, 0, count)
    }
}

/** Fills [area] with the middle of a picture. */
fun centreCrop(picture: ByteArray, area: Rect): Bitmap? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(picture, 0, picture.size, options)
    if (options.outWidth <= 0) return null
    options.inJustDecodeBounds = false
    options.inSampleSize = 1
    while (options.outWidth / (options.inSampleSize * 2) >= area.width() &&
        options.outHeight / (options.inSampleSize * 2) >= area.height()
    ) {
        options.inSampleSize *= 2
    }
    val source = BitmapFactory.decodeByteArray(picture, 0, picture.size, options) ?: return null
    val scale = maxOf(area.width() / source.width.toFloat(), area.height() / source.height.toFloat())
    val width = (area.width() / scale).roundToInt().coerceAtMost(source.width)
    val height = (area.height() / scale).roundToInt().coerceAtMost(source.height)
    val left = (source.width - width) / 2
    val top = (source.height - height) / 2
    return createBitmap(area.width(), area.height()).also {
        Canvas(it).drawBitmap(source, Rect(left, top, left + width, top + height), area, smooth())
    }
}

/** An icon that fills its square fills the circle. An icon with its own shape becomes smaller, on the tile colour. */
fun iconCircle(icon: Drawable, size: Int): Bitmap {
    val square = createBitmap(size, size)
    val canvas = Canvas(square)
    if (icon is AdaptiveIconDrawable) {
        // A launcher shows the middle two thirds of an adaptive icon.
        for (layer in listOfNotNull(icon.background, icon.foreground)) {
            layer.setBounds(-size / 4, -size / 4, size + size / 4, size + size / 4)
            layer.draw(canvas)
        }
        return square.rounded(size / 2f)
    }
    icon.setBounds(0, 0, size, size)
    icon.draw(canvas)
    val last = size - 1
    val corners = listOf(square.getPixel(0, 0), square.getPixel(last, 0), square.getPixel(0, last), square.getPixel(last, last))
    if (corners.any { Color.alpha(it) < 255 }) {
        val edge = size / 7
        canvas.drawColor(Palette.TILE)
        icon.setBounds(edge, edge, size - edge, size - edge)
        icon.draw(canvas)
    }
    return square.rounded(size / 2f)
}

fun Bitmap.rounded(radius: Float): Bitmap = createBitmap(width, height).also {
    val paint = smooth().apply { shader = BitmapShader(this@rounded, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    Canvas(it).drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, paint)
}

private fun smooth() = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
