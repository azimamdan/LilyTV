package io.github.azimamdan.lilytv

/** The scroll position nearest to [current] that shows the item at [index] completely. */
fun scrollToShow(index: Int, current: Float, itemSize: Float, stride: Float, viewport: Float): Float {
    val start = index * stride
    return current.coerceIn(start + itemSize - viewport, start).coerceAtLeast(0f)
}
