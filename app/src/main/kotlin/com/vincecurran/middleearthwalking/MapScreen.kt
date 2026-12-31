package com.vincecurran.middleearthwalking

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vincecurran.middleearthwalking.journey.Character
import com.vincecurran.middleearthwalking.journey.Companion
import com.vincecurran.middleearthwalking.journey.MapPoint
import com.vincecurran.middleearthwalking.journey.Progress
import com.vincecurran.middleearthwalking.journey.Routes
import com.vincecurran.middleearthwalking.journey.Side
import com.vincecurran.middleearthwalking.journey.pathTo
import com.vincecurran.middleearthwalking.journey.point
import com.vincecurran.middleearthwalking.journey.pointAt
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private val Paper = Color(0xFFF7F1DF)
private val Ink = Color(0xFF33281C)
private val DeepWater = Color(0xFF2F6274)

/** Around the map, when it is zoomed out so far that its edges show. */
private val Beyond = Color(0xFFE4DAC0)
private val You = Color(0xFFB3401F)
private val Fellowship = Color(0xFF24506B)
private val Friend = Color(0xFF6B2F6B)

private val Wizard = Color(0xFF5B6470)
private val Other = Color(0xFF4F5A1F)
private val Foe = Color(0xFF6E1F2B)
private val Rider = Color(0xFF17131A)

private const val MAX_ZOOM = 9f

/** Shows [center] in the middle of the canvas, with [scale] pixels to a map unit. */
internal class View(val center: MapPoint, val scale: Float, val size: Size) {
    fun place(p: MapPoint) = Offset(
        size.width / 2 + (p.x - center.x) * scale,
        size.height / 2 + (p.y - center.y) * scale,
    )
}

/** Keeps the view on the map. A view wider than the map stays centred on it. */
private fun keepOnMap(center: MapPoint, scale: Float, size: Size): MapPoint {
    fun keep(at: Float, from: Float, to: Float, span: Float) =
        if (span >= to - from) (from + to) / 2 else at.coerceIn(from + span / 2, to - span / 2)
    return MapPoint(
        keep(center.x, MapArt.west, MapArt.east, size.width / scale),
        keep(center.y, MapArt.north, MapArt.south, size.height / scale),
    )
}

/** The size of a mile on screen above which small regions, woods and hills are named. */
private val SMALL_NAMES = 0.4.dp

/** How far in to zoom, at least, when someone is picked from the list. */
private const val CLOSE_UP = 5.5f

/** A map that pans and zooms, with the player, their route, the player's [friends], and the Fellowship and [characters] on the same day. */
@Composable
fun JourneyMap(
    progress: Progress,
    companions: List<Companion>,
    friends: List<Walker>,
    characters: List<Character>,
    modifier: Modifier = Modifier,
) {
    val here = progress.point
    val text = rememberTextMeasurer(cacheSize = 256)
    val assets = LocalContext.current.assets
    val scope = rememberCoroutineScope()
    val tiles = remember { MapTiles(assets, scope) }
    // How many times bigger than the whole map. Null fills the screen, which is how the map opens.
    var zoom by remember { mutableStateOf<Float?>(null) }
    var center by remember { mutableStateOf(here) }
    LaunchedEffect(progress.route) { center = here }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val listHeight = maxHeight * 0.45f
        Column {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
                val wholeMap = size.width / (MapArt.east - MapArt.west)
                // Pinching out from this shows the whole width.
                val filled = max(wholeMap, size.height / (MapArt.south - MapArt.north))
                Canvas(
                    Modifier.fillMaxSize()
                        .semantics { contentDescription = describe(progress) }
                        .pointerInput(size) {
                            detectTransformGestures { focus, pan, change, _ ->
                                val scale = zoom?.let { it * wholeMap } ?: filled
                                val from = keepOnMap(center, scale, size)
                                val zoomed = (scale * change).coerceIn(wholeMap, wholeMap * MAX_ZOOM)
                                // Hold the spot under the fingers still while zooming.
                                val fromMiddle = Offset(focus.x - size.width / 2, focus.y - size.height / 2)
                                val moved = MapPoint(
                                    from.x + fromMiddle.x / scale - (fromMiddle.x + pan.x) / zoomed,
                                    from.y + fromMiddle.y / scale - (fromMiddle.y + pan.y) / zoomed,
                                )
                                zoom = zoomed / wholeMap
                                center = keepOnMap(moved, zoomed, size)
                            }
                        },
                ) {
                    val scale = zoom?.let { it * wholeMap } ?: filled
                    val view = View(keepOnMap(center, scale, size), scale, size)
                    drawRect(Beyond)
                    tiles.draw(this, view)
                    drawRoute(view, progress)
                    drawPeopleAndNames(view, progress, companions, friends, characters, text)
                }
            }
            Surface { MapCredit() }
            WhoIsWhere(friends, companions, characters, listHeight) {
                center = it
                zoom = max(zoom ?: 0f, CLOSE_UP)
            }
        }
    }
}

private const val MAP_PAGE = "https://github.com/Jean-Tinland/middle-earth"
private const val SOURCE_PAGE = "https://github.com/VinceCurran/middle-earth-walking"
private const val LICENCE_PAGE = "https://www.gnu.org/licenses/gpl-3.0.html"

@Composable
private fun MapCredit() {
    var open by rememberSaveable { mutableStateOf(false) }
    Text(
        "Map by Jean Tinland, GPL-3.0",
        Modifier.fillMaxWidth().clickable(onClickLabel = "About the map") { open = true }.padding(horizontal = 16.dp, vertical = 6.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
    )
    if (open) {
        val links = LocalUriHandler.current
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("About the map") },
            text = {
                Column {
                    Text(
                        "The map is Jean Tinland's Middle-earth map, used under the GNU General Public License, version 3. " +
                            "In December 2026 it was cropped, made smaller and cut into tiles for this app, " +
                            "and names and roads were added on top.\n\nMiddle-earth Walking is free software under the " +
                            "same licence, and comes with no warranty. You can get its source code, change it and share it.",
                    )
                    TextButton({ links.openUri(MAP_PAGE) }) { Text("Jean Tinland's map") }
                    TextButton({ links.openUri(SOURCE_PAGE) }) { Text("This app's source code") }
                    TextButton({ links.openUri(LICENCE_PAGE) }) { Text("The licence") }
                }
            },
            confirmButton = { TextButton({ open = false }) { Text("Close") } },
        )
    }
}

/** Says what everyone is doing, since a mark on the map can't. Tapping someone calls [onFind] with their place. */
@Composable
private fun WhoIsWhere(
    friends: List<Walker>,
    companions: List<Companion>,
    characters: List<Character>,
    maxHeight: Dp,
    onFind: (MapPoint) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val abroad = companions.filter { it.whereabouts != null }
    Surface(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Who is where today", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                TextButton({ open = !open }) { Text(if (open) "Show less" else "Show everyone") }
            }
            LazyColumn(Modifier.heightIn(max = maxHeight)) {
                val (main, others) = characters.partition { it.side == Side.GANDALF || it.side == Side.RIDER }
                items(friends.sortedByDescending { it.kmFromBagEnd }, key = { it.id }) { PersonRow(it.name, news(it)) { onFind(it.progress.point) } }
                items(main) { PersonRow(it.name, it.note) { onFind(it.point) } }
                if (open) {
                    items(abroad) { member ->
                        PersonRow(member.route.walkers, place(member)) { member.whereabouts?.let { onFind(it.point) } }
                    }
                    items(others) { PersonRow(it.name, it.note) { onFind(it.point) } }
                }
            }
        }
    }
}

@Composable
private fun PersonRow(name: String, note: String, onFind: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Find on the map", onClick = onFind).padding(vertical = 6.dp)) {
        Text(name, style = MaterialTheme.typography.titleSmall)
        Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun describe(progress: Progress): String {
    val next = progress.next ?: return "Map of Middle-earth. You are at ${progress.last.name}."
    return "Map of Middle-earth. You are between ${progress.last.name} and ${next.name}."
}

private fun View.straightPoints(points: List<MapPoint>) = points.map(::place)

private fun View.straight(points: List<MapPoint>): Path = Path().apply {
    straightPoints(points).forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
}

private fun DrawScope.drawRoute(view: View, progress: Progress) {
    val route = progress.route
    val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
    val road = view.straight(route.pathTo(route.totalKm))
    drawPath(road, Paper.copy(alpha = 0.6f), style = Stroke(4.5.dp.toPx(), join = StrokeJoin.Round))
    drawPath(road, Ink, style = Stroke(1.8.dp.toPx(), pathEffect = dash))
    drawPath(
        view.straight(route.pathTo(progress.km)),
        You,
        style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawPeopleAndNames(
    view: View,
    progress: Progress,
    companions: List<Companion>,
    friends: List<Walker>,
    characters: List<Character>,
    text: TextMeasurer,
) {
    val taken = mutableListOf<Rect>()
    // Names may cross the road if they have to, but rather not.
    val road = roadside(view.straightPoints(progress.route.pathTo(progress.route.totalKm)), 8.dp.toPx(), 2.5.dp.toPx())
    val you = view.place(progress.point)
    val near = 14.dp.toPx()
    val members = companions.sortedBy { Routes.all.indexOf(it.route) }
        .mapNotNull { c -> c.whereabouts?.let { c.route.walkers to it.point } }
    val groups = gather(members, view, near).map { Group(it.first, it.second, Fellowship) } +
        gather(friends.map { it.name to it.progress.route.pointAt(it.km) }, view, near)
            .map { Group(it.first, it.second, Friend) } +
        listOf(Side.GANDALF to Wizard, Side.RIDER to Rider, Side.FRIEND to Other, Side.FOE to Foe).flatMap { (side, color) ->
            gather(characters.filter { it.side == side }.map { it.name to it.point }, view, near)
                .map { Group(it.first, it.second, color) }
        }

    fun dot(at: Offset, radius: Float, color: Color) {
        drawCircle(Paper, radius + 1.5.dp.toPx(), at)
        drawCircle(color, radius, at)
        taken += Rect(at, radius + 2.dp.toPx())
    }

    /** Enemies get a diamond, so they stand out by shape as well as colour. */
    fun diamond(at: Offset, radius: Float, color: Color) {
        fun shape(r: Float) = Path().apply {
            moveTo(at.x, at.y - r)
            lineTo(at.x + r, at.y)
            lineTo(at.x, at.y + r)
            lineTo(at.x - r, at.y)
            close()
        }
        drawPath(shape(radius + 2.dp.toPx()), Paper)
        drawPath(shape(radius), color)
        taken += Rect(at, radius)
    }

    /**
     * Writes [words] beside [at], on the side with room that hides least of the road. If there is no room, or they
     * would hide the road and it should be [clear], skips them unless they [must] be there.
     */
    fun write(words: String, at: Offset, gap: Float, style: TextStyle, must: Boolean = false, clear: Boolean = false) {
        val layout = text.measure(words, style, constraints = Constraints(maxWidth = 130.dp.roundToPx()))
        val w = layout.size.width.toFloat()
        val h = layout.size.height.toFloat()
        // Above or below, a name may slide sideways to stay on screen, but not so far that it loses its dot.
        val middle = (at.x - w / 2).coerceIn(0f, max(0f, size.width - w)).coerceIn(at.x - w, at.x)
        val spots = listOf(
            Offset(at.x + gap, at.y - h / 2),
            Offset(at.x - gap - w, at.y - h / 2),
            Offset(middle, at.y - gap - h),
            Offset(middle, at.y + gap),
            Offset(at.x + gap, at.y + gap / 2),
            Offset(at.x + gap, at.y - gap / 2 - h),
            Offset(at.x - gap - w, at.y + gap / 2),
            Offset(at.x - gap - w, at.y - gap / 2 - h),
        ).map { Rect(it, Size(w, h)) }
        val whole = Rect(Offset.Zero, size)
        val onScreen = spots.filter { it.left >= 0 && it.top >= 0 && it.right <= whole.right && it.bottom <= whole.bottom }
        fun hidden(r: Rect) = road.count { it.overlaps(r) }
        val spot = onScreen.filter { r -> taken.none { it.overlaps(r) } && (!clear || hidden(r) == 0) }.minByOrNull(::hidden)
            ?: (if (must) onScreen.minByOrNull { r -> taken.sumOf { covered(it, r) } } else null)
            ?: return
        taken += spot
        drawOutlined(layout, spot.topLeft)
    }

    val name = TextStyle(Ink, 12.sp, FontWeight.Medium)

    progress.route.stops.forEach { stop ->
        stop.at?.let { drawCircle(Ink, if (stop.main) 3.dp.toPx() else 2.dp.toPx(), view.place(it)) }
    }
    // Enemies go underneath and bigger, so that a diamond still shows when a dot lands on it.
    groups.filter { it.color == Rider }.forEach { diamond(it.at, 12.dp.toPx(), Rider) }
    groups.filter { it.color == Foe }.forEach { diamond(it.at, 11.dp.toPx(), Foe) }
    // People standing in one place are drawn as rings, with the first group in the middle and the player inside them all.
    val dots = groups.filter { it.color != Rider && it.color != Foe }
    dots.withIndex().reversed().forEach { (i, group) ->
        fun near(other: Offset) = (group.at - other).getDistance() < 3.dp.toPx()
        val inside = dots.take(i).count { near(it.at) } + if (near(you)) 1 else 0
        dot(group.at, (6 + 3 * inside).dp.toPx(), group.color)
    }
    dot(you, 6.5.dp.toPx(), You)

    write("You", you, 11.dp.toPx(), TextStyle(You, 14.sp, FontWeight.Bold), must = true)
    // The list below the map names everyone, so the others may go unnamed here when it is crowded.
    val (extras, leads) = groups.partition { it.color == Other || it.color == Foe }
    // Friends choose their spots first, because theirs are the names the player looks for.
    leads.sortedBy { it.color != Friend }.forEach { (at, names, color) ->
        write(names.joinToString(", "), at, 10.dp.toPx(), TextStyle(color, 12.sp, FontWeight.Bold), must = true)
    }
    // Someone standing under the player is hidden, so their name would seem to belong to somewhere else.
    extras.filter { (it.at - you).getDistance() > near }.forEach { (at, names, color) ->
        write(names.joinToString(", "), at, 14.dp.toPx(), TextStyle(color, 11.sp, FontWeight.Medium), clear = true)
    }

    val route = progress.route
    val first = listOfNotNull(progress.next, route.end, route.start, progress.last)
    (first + route.waypoints).distinct().forEach { write(it.name, view.place(it.at), 6.dp.toPx(), name) }
    val smallName = name.copy(fontSize = 10.sp, fontWeight = FontWeight.Normal)
    route.stops.filterNot { it.main }.forEach { stop ->
        stop.at?.let { write(stop.name, view.place(it), 5.dp.toPx(), smallName, clear = true) }
    }

    val screen = Rect(Offset.Zero, size)
    // Zoomed far out, there is only room for the big names.
    MapArt.names.filter { !it.small || view.scale > SMALL_NAMES.toPx() }.forEach { name ->
        val style = TextStyle(
            if (name.water) DeepWater else Ink.copy(alpha = 0.75f),
            if (name.small) 11.sp else 15.sp,
            if (name.small) FontWeight.Normal else FontWeight.Medium,
            if (name.small || name.water) FontStyle.Italic else FontStyle.Normal,
            fontFamily = FontFamily.Serif,
            letterSpacing = if (name.small) 0.8.sp else 3.sp,
        )
        val layout = text.measure(name.title, style)
        val middle = Offset(layout.size.width / 2f, layout.size.height / 2f)
        val nudge = 16.dp.toPx()
        val at = listOf(Offset.Zero, Offset(0f, nudge), Offset(0f, -nudge), Offset(nudge, 0f), Offset(-nudge, 0f))
            .map { view.place(name.at) + it }
            .firstOrNull { at -> letters(at, layout.size.width.toFloat(), layout.size.height.toFloat(), name.turn).let { l ->
                l.all { box -> screen.contains(box.topLeft) && screen.contains(box.bottomRight) } &&
                    l.none { box -> taken.any(box::overlaps) || road.any(box::overlaps) }
            } } ?: return@forEach
        taken += letters(at, layout.size.width.toFloat(), layout.size.height.toFloat(), name.turn)
        rotate(name.turn, at) { drawOutlined(layout, at - middle, if (name.water) null else Paper.copy(alpha = 0.7f)) }
    }
}

/** Small boxes along a line of text [width] by [height] around [at], so that turned names take up only the room they need. */
private fun letters(at: Offset, width: Float, height: Float, turn: Float): List<Rect> {
    val angle = turn * PI.toFloat() / 180
    val count = max(1, (width / height).roundToInt())
    return List(count) {
        val along = ((it + 0.5f) / count - 0.5f) * width
        Rect(at + Offset(cos(angle) * along, sin(angle) * along), height / 2)
    }
}

/** Small boxes along the road, [gap] pixels apart. */
private fun roadside(road: List<Offset>, gap: Float, radius: Float): List<Rect> = road.zipWithNext().flatMap { (a, b) ->
    val steps = max(1, ((b - a).getDistance() / gap).roundToInt())
    List(steps) { Rect(a + (b - a) * (it.toFloat() / steps), radius) }
}

/** Writes over a land-coloured outline, so words stay readable across roads, rivers and mountains. */
private fun DrawScope.drawOutlined(layout: TextLayoutResult, topLeft: Offset, outline: Color? = Paper.copy(alpha = 0.85f)) {
    if (outline != null) drawText(layout, outline, topLeft, drawStyle = Stroke(3.5.dp.toPx(), join = StrokeJoin.Round))
    // Naming the style again matters: a text layout remembers the last one it was drawn with.
    drawText(layout, topLeft = topLeft, drawStyle = Fill)
}

/** The area two rectangles share. */
private fun covered(a: Rect, b: Rect): Double =
    if (a.overlaps(b)) a.intersect(b).let { it.width.toDouble() * it.height } else 0.0

/** People drawn under one dot. */
private data class Group(val at: Offset, val names: List<String>, val color: Color)

/** Puts people closer than [near] pixels under one dot, so their names don't pile up. */
private fun gather(people: List<Pair<String, MapPoint>>, view: View, near: Float): List<Pair<Offset, List<String>>> {
    val groups = mutableListOf<Pair<Offset, MutableList<String>>>()
    people.forEach { (name, point) ->
        val at = view.place(point)
        val group = groups.firstOrNull { (it.first - at).getDistance() < near }
        if (group != null) group.second += name else groups += at to mutableListOf(name)
    }
    return groups
}
