package com.vincecurran.middleearthwalking

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.vincecurran.middleearthwalking.journey.MapPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val TILE = 512

/** The sizes in pixels that tools/map-tiles.py saves the map in, from the coarsest to the finest. */
private val levels = listOf(IntSize(2532, 1542), IntSize(5064, 3084), IntSize(10_128, 6168))

private data class Tile(val level: Int, val row: Int, val column: Int)

/**
 * Jean Tinland's map of Middle-earth (GPL-3.0, https://github.com/Jean-Tinland/middle-earth), read from the app's
 * assets a tile at a time. The coarsest level is always in memory, and shows until sharper tiles are ready.
 */
internal class MapTiles(private val assets: AssetManager, private val scope: CoroutineScope) {
    private val coarse = mutableMapOf<Tile, ImageBitmap>()
    private val sharp = object : LruCache<Tile, ImageBitmap>(48 * 1024) {
        override fun sizeOf(key: Tile, value: ImageBitmap) = value.width * value.height * 4 / 1024
    }
    private val loading = mutableSetOf<Tile>()
    private val reader = Dispatchers.IO.limitedParallelism(2)

    /** Goes up with every tile that arrives. Drawing reads it, so the map is drawn again then. */
    private var arrived by mutableIntStateOf(0)

    /** Only ever called from the main thread, as is everything else here but the decoding. */
    private fun find(tile: Tile): ImageBitmap? {
        (coarse[tile] ?: sharp[tile])?.let { return it }
        if (loading.add(tile)) {
            scope.launch {
                val image = withContext(reader) {
                    assets.open("map/${tile.level}/${tile.row}-${tile.column}.webp").use(BitmapFactory::decodeStream)
                }.asImageBitmap()
                if (tile.level == 0) coarse[tile] = image else sharp.put(tile, image)
                loading -= tile
                arrived++
            }
        }
        return null
    }

    fun draw(scope: DrawScope, view: View) = with(scope) {
        arrived
        val corner = view.place(MapPoint(MapArt.west, MapArt.north))
        val land = Size((MapArt.east - MapArt.west) * view.scale, (MapArt.south - MapArt.north) * view.scale)
        val wanted = levels.indexOfFirst { it.width >= land.width }.let { if (it < 0) levels.lastIndex else it }
        for (level in setOf(0, wanted)) {
            val zoom = land.width / levels[level].width
            // The rows or columns of tiles that a stretch of the screen from 0 to [end] can see.
            fun seen(start: Float, end: Float, pixels: Int): IntRange {
                val last = (pixels - 1) / TILE
                return (-start / (TILE * zoom)).toInt().coerceIn(0, last)..((end - start) / (TILE * zoom)).toInt().coerceIn(0, last)
            }
            val rows = seen(corner.y, size.height, levels[level].height)
            val columns = seen(corner.x, size.width, levels[level].width)
            // With less room than one screen needs, tiles would push each other out and load for ever.
            val needed = rows.count() * columns.count() * TILE * TILE * 4 / 1024
            if (level > 0 && sharp.maxSize() < needed) sharp.resize(needed)
            for (row in rows) {
                for (column in columns) {
                    val image = find(Tile(level, row, column)) ?: continue
                    // Rounding each edge, not each size, keeps neighbours touching.
                    val left = (corner.x + column * TILE * zoom).roundToInt()
                    val top = (corner.y + row * TILE * zoom).roundToInt()
                    val right = (corner.x + (column * TILE + image.width) * zoom).roundToInt()
                    val bottom = (corner.y + (row * TILE + image.height) * zoom).roundToInt()
                    drawImage(image, dstOffset = IntOffset(left, top), dstSize = IntSize(right - left, bottom - top))
                }
            }
        }
    }
}
