package com.example.gl

/** Maps full-canvas NDC to a region of the reusable output framebuffer.
 * Spatial passes always sample the full input and shared pyramids, including
 * all neighbours outside this region. No tile-local blur or edge padding.
 */
internal class ExportTile(
    val left: Int, val top: Int, val width: Int, val height: Int,
    canvasWidth: Int, canvasHeight: Int
) {
    val scaleX = canvasWidth.toFloat() / width
    val scaleY = canvasHeight.toFloat() / height
    val offsetX = (canvasWidth - width - 2f * left) / width
    val offsetY = (canvasHeight - height - 2f * top) / height
}

internal inline fun forEachExportTile(
    width: Int, height: Int, limit: Int, stripHeight: Int = limit, draw: (ExportTile) -> Unit
) {
    require(width > 0 && height > 0 && limit > 0 && stripHeight in 1..limit)
    for (y in 0 until height step stripHeight) for (x in 0 until width step limit) {
        draw(ExportTile(x, y, minOf(limit, width - x), minOf(stripHeight, height - y), width, height))
    }
}
