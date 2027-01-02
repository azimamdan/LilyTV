package io.github.azimamdan.lilytv

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Episode(val season: Int, val number: Int)

/** A title without an [episode] is a film. [progress] is from 0 to 1. */
data class Title(
    val name: String,
    val episode: Episode? = null,
    @DrawableRes val picture: Int? = null,
    val progress: Float? = null,
)

data class App(val name: String, @DrawableRes val icon: Int)

/** Decodes each picture one time, away from the main thread, and keeps it. */
class Pictures(private val resources: Resources, private val dispatcher: CoroutineDispatcher = Dispatchers.IO) {
    private val loaded = mutableStateMapOf<Int, ImageBitmap>()

    operator fun get(@DrawableRes id: Int?): ImageBitmap? = loaded[id]

    suspend fun load(@DrawableRes id: Int) {
        if (id in loaded) return
        val options = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.HARDWARE
        }
        val bitmap = withContext(dispatcher) { BitmapFactory.decodeResource(resources, id, options) } ?: return
        loaded[id] = bitmap.asImageBitmap()
    }
}

/** Invented content for the early check. The readers of build step 3 replace it. */
val sampleTitles = listOf(
    Title("Harbour of Small Bells", Episode(2, 4), R.drawable.picture_harbour, 0.62f),
    Title("The Quiet Orchard", Episode(1, 7), null, 0.18f),
    Title("Under the Pine Roof", null, R.drawable.picture_forest, 0.41f),
    Title("Night Shift on Alder Street", Episode(1, 2), R.drawable.picture_city),
    Title("A Map of Warm Sand", Episode(3, 1), R.drawable.picture_desert, 0.05f),
    Title("Nine Winters", null, R.drawable.picture_snow, 0.77f),
    Title("The Ringed Planet", Episode(1, 5), R.drawable.picture_space, 0.33f),
    Title("Slow Train to Merrow", null, R.drawable.picture_train, 0.9f),
    Title("Reef Keepers", Episode(4, 10), R.drawable.picture_reef, 0.5f),
    Title("The Window Plant", null, R.drawable.picture_window, 0.25f),
)

val sampleApps = listOf(
    App("Films", R.drawable.app_films),
    App("Series", R.drawable.app_series),
    App("Music", R.drawable.app_music),
    App("Live channels", R.drawable.app_live),
    App("Radio", R.drawable.app_radio),
    App("Photos", R.drawable.app_photos),
    App("Podcasts", R.drawable.app_podcasts),
    App("Games", R.drawable.app_games),
    App("Weather", R.drawable.app_weather),
    App("News", R.drawable.app_news),
    App("Children", R.drawable.app_kids),
    App("Recipes", R.drawable.app_recipes),
)
