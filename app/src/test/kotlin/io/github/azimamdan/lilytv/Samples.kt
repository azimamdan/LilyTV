package io.github.azimamdan.lilytv

import android.graphics.BitmapFactory
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.robolectric.RuntimeEnvironment

/** Invented content. */
const val FILMS = "test.films"

private fun title(name: String, episode: Episode?, picture: String?, progress: Float?) =
    Title(FILMS, "Films", name, episode, film = episode == null, picture = picture, progress = progress)

val sampleTitles = listOf(
    title("Harbour of Small Bells", Episode(2, 4), "picture_harbour", 0.62f),
    title("The Quiet Orchard", Episode(1, 7), null, 0.18f),
    title("Under the Pine Roof", null, "picture_forest", 0.41f),
    title("Night Shift on Alder Street", Episode(1, 2), "picture_city", null),
    title("A Map of Warm Sand", Episode(3, 1), "picture_desert", 0.05f),
    title("Nine Winters", null, "picture_snow", 0.77f),
    title("The Ringed Planet", Episode(1, 5), "picture_space", 0.33f),
    title("Slow Train to Merrow", null, "picture_train", 0.9f),
    title("Reef Keepers", Episode(4, 10), "picture_reef", 0.5f),
    title("The Window Plant", null, "picture_window", 0.25f),
)

val sampleApps = listOf(
    "Films", "Series", "Music", "Live", "Radio", "Photos", "Podcasts", "Games", "Weather", "News", "Kids", "Recipes",
).map { App("test.${it.lowercase()}", it) }

fun samplePicture(name: String): ByteArray? =
    Samples::class.java.getResourceAsStream("/pictures/$name.webp")?.use { it.readBytes() }

private object Samples

/** A picture or an icon without a file is absent. */
fun samplePictures() = Pictures(CoroutineScope(Dispatchers.Unconfined)) { picture ->
    when (picture) {
        is Picture.Wide -> samplePicture(picture.address)?.let { centreCrop(it, Rect(0, 0, 288, 162)) }?.rounded(10f)
        is Picture.Icon -> samplePicture("app_" + picture.app.removePrefix("test."))?.let {
            val resources = RuntimeEnvironment.getApplication().resources
            iconCircle(BitmapDrawable(resources, BitmapFactory.decodeByteArray(it, 0, it.size)), 88)
        }
    }?.asImageBitmap()
}
