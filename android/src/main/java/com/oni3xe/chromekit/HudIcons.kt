package com.oni3xe.chromekit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.theme.CybrTheme

/**
 * HUD line icons (edge, opt-in). One 24-unit grid, one 2-unit stroke, square caps, miter joins, straight
 * lines only (45-degree cuts, no curves), so they sit with the chamfer controls. Each icon is a list of
 * point arrays; the same data builds the ImageVector and draws straight into a DrawScope glyph.
 * Original drawings, MIT like the rest of the kit, no brand marks.
 */
object HudIcons {
    /** Grid units per side. */
    const val GRID = 24f

    /** Stroke width in grid units. */
    const val STROKE = 2f

    /** Send: an angular dart. */
    val Send: ImageVector by lazy { vector("Send") }
    /** Attach: a chamfered clip. */
    val Attach: ImageVector by lazy { vector("Attach") }
    /** Search: an octagon lens and a 45-degree handle. */
    val Search: ImageVector by lazy { vector("Search") }
    /** Clear a field: a cross in a cut frame. */
    val Clear: ImageVector by lazy { vector("Clear") }
    /** Close: a plain cross. */
    val Close: ImageVector by lazy { vector("Close") }
    /** Back: an arrow to the start edge. */
    val Back: ImageVector by lazy { vector("Back") }
    /** Menu: three bars. */
    val Menu: ImageVector by lazy { vector("Menu") }
    /** More: three square dots. */
    val More: ImageVector by lazy { vector("More") }
    /** Settings: two slider rails with square knobs. */
    val Settings: ImageVector by lazy { vector("Settings") }
    /** Pin: a pushpin. */
    val Pin: ImageVector by lazy { vector("Pin") }
    /** Unpin: the pushpin struck through. */
    val Unpin: ImageVector by lazy { vector("Unpin") }
    /** Archive: a box with a lid and a slot. */
    val Archive: ImageVector by lazy { vector("Archive") }
    /** Unarchive: the box with an arrow out. */
    val Unarchive: ImageVector by lazy { vector("Unarchive") }
    /** Delete: a cut bin. */
    val Delete: ImageVector by lazy { vector("Delete") }
    /** Copy: two cut sheets. */
    val Copy: ImageVector by lazy { vector("Copy") }
    /** Call: an angular handset. */
    val Call: ImageVector by lazy { vector("Call") }
    /** Contact: an octagon head on square shoulders. */
    val Contact: ImageVector by lazy { vector("Contact") }
    /** Image: a cut frame, a ridge and a square sun. */
    val Image: ImageVector by lazy { vector("Image") }
    /** Notification: an angular bell. */
    val Notification: ImageVector by lazy { vector("Notification") }
    /** Check: a tick. */
    val Check: ImageVector by lazy { vector("Check") }
    /** Warning: a triangle with a bar and a dot. */
    val Warning: ImageVector by lazy { vector("Warning") }
    /** Edit: a pencil. */
    val Edit: ImageVector by lazy { vector("Edit") }
    /** Mark read: a bubble with a tick. */
    val MarkRead: ImageVector by lazy { vector("MarkRead") }
    /** Chat: a bubble with two text lines. */
    val Chat: ImageVector by lazy { vector("Chat") }
    /** Plus: new or add. */
    val Plus: ImageVector by lazy { vector("Plus") }
    /** A chevron to the end edge (row affordance). */
    val ChevronEnd: ImageVector by lazy { vector("ChevronEnd") }
    /** Save to device: a down arrow into a tray. */
    val Save: ImageVector by lazy { vector("Save") }
    /** Retry: an octagon loop with an arrow head. */
    val Retry: ImageVector by lazy { vector("Retry") }
    /** Exit: a frame open to the end with an arrow out. */
    val Exit: ImageVector by lazy { vector("Exit") }

    /** Every icon, by name, in gallery order. */
    val all: List<ImageVector> by lazy { specs.keys.map { vector(it) } }

    /** A glyph for [HudChamferIconButton] or [HudDeckAction]: draws [icon] centred, [inset] from each edge. */
    fun glyph(icon: ImageVector, inset: Dp = 0.dp): DrawScope.(Color) -> Unit = { color -> drawHudIcon(icon, color, inset.toPx()) }

    internal class Shape(val p: FloatArray, val closed: Boolean, val filled: Boolean)

    private fun s(vararg p: Float) = Shape(p, closed = false, filled = false)
    private fun c(vararg p: Float) = Shape(p, closed = true, filled = false)

    /** A filled square dot of side [size] centred on x, y. */
    private fun d(x: Float, y: Float, size: Float): Shape {
        val h = size / 2f
        return Shape(floatArrayOf(x - h, y - h, x + h, y - h, x + h, y + h, x - h, y + h), closed = true, filled = true)
    }

    internal val specs: Map<String, List<Shape>> = linkedMapOf(
        "Send" to listOf(c(4f, 4f, 20f, 12f, 4f, 20f, 7f, 12f), s(7f, 12f, 13f, 12f)),
        "Attach" to listOf(s(16f, 9f, 16f, 17f, 13f, 20f, 10f, 20f, 7f, 17f, 7f, 6f, 9f, 4f, 11f, 4f, 13f, 6f, 13f, 16f, 12f, 17f, 11f, 16f, 11f, 9f)),
        "Search" to listOf(c(7f, 3f, 13f, 3f, 16f, 6f, 16f, 12f, 13f, 15f, 7f, 15f, 4f, 12f, 4f, 6f), s(15f, 15f, 20f, 20f)),
        "Clear" to listOf(c(3f, 7f, 7f, 3f, 21f, 3f, 21f, 17f, 17f, 21f, 3f, 21f), s(9f, 9f, 15f, 15f), s(15f, 9f, 9f, 15f)),
        "Close" to listOf(s(5f, 5f, 19f, 19f), s(19f, 5f, 5f, 19f)),
        "Back" to listOf(s(10f, 5f, 3f, 12f, 10f, 19f), s(3f, 12f, 21f, 12f)),
        "Menu" to listOf(s(4f, 6f, 20f, 6f), s(4f, 12f, 20f, 12f), s(4f, 18f, 20f, 18f)),
        "More" to listOf(d(5f, 12f, 3f), d(12f, 12f, 3f), d(19f, 12f, 3f)),
        "Settings" to listOf(s(4f, 7f, 7f, 7f), c(7f, 5f, 11f, 5f, 11f, 9f, 7f, 9f), s(11f, 7f, 20f, 7f), s(4f, 17f, 13f, 17f), c(13f, 15f, 17f, 15f, 17f, 19f, 13f, 19f), s(17f, 17f, 20f, 17f)),
        "Pin" to listOf(c(9f, 3f, 15f, 3f, 14f, 4f, 14f, 9f, 17f, 13f, 7f, 13f, 10f, 9f, 10f, 4f), s(12f, 13f, 12f, 21f)),
        "Unpin" to listOf(c(9f, 3f, 15f, 3f, 14f, 4f, 14f, 9f, 17f, 13f, 7f, 13f, 10f, 9f, 10f, 4f), s(12f, 13f, 12f, 21f), s(3f, 3f, 21f, 21f)),
        "Archive" to listOf(c(3f, 4f, 21f, 4f, 21f, 8f, 3f, 8f), s(5f, 8f, 5f, 20f, 19f, 20f, 19f, 8f), s(10f, 12f, 14f, 12f)),
        "Unarchive" to listOf(c(3f, 4f, 21f, 4f, 21f, 8f, 3f, 8f), s(5f, 8f, 5f, 20f, 19f, 20f, 19f, 8f), s(12f, 18f, 12f, 11f), s(9f, 14f, 12f, 11f, 15f, 14f)),
        "Delete" to listOf(s(3f, 6f, 21f, 6f), s(9f, 6f, 9f, 3f, 15f, 3f, 15f, 6f), s(6f, 6f, 6f, 19f, 8f, 21f, 16f, 21f, 18f, 19f, 18f, 6f), s(10f, 10f, 10f, 17f), s(14f, 10f, 14f, 17f)),
        "Copy" to listOf(c(10f, 8f, 20f, 8f, 20f, 18f, 18f, 20f, 8f, 20f, 8f, 10f), s(4f, 16f, 4f, 6f, 6f, 4f, 16f, 4f)),
        "Call" to listOf(c(3f, 5f, 5f, 3f, 9f, 3f, 11f, 8f, 8f, 10f, 14f, 16f, 16f, 13f, 21f, 15f, 21f, 19f, 19f, 21f, 13f, 21f, 3f, 11f)),
        "Contact" to listOf(c(10f, 3f, 14f, 3f, 16f, 5f, 16f, 9f, 14f, 11f, 10f, 11f, 8f, 9f, 8f, 5f), s(4f, 21f, 4f, 17f, 7f, 14f, 17f, 14f, 20f, 17f, 20f, 21f)),
        "Image" to listOf(c(3f, 7f, 5f, 5f, 21f, 5f, 21f, 17f, 19f, 19f, 3f, 19f), s(6f, 16f, 10f, 12f, 13f, 15f, 15f, 13f, 18f, 16f), d(16f, 9f, 2f)),
        "Notification" to listOf(c(10f, 4f, 14f, 4f, 18f, 8f, 18f, 15f, 20f, 17f, 4f, 17f, 6f, 15f, 6f, 8f), s(10f, 20f, 14f, 20f)),
        "Check" to listOf(s(4f, 12f, 9f, 17f, 20f, 6f)),
        "Warning" to listOf(c(12f, 3f, 22f, 20f, 2f, 20f), s(12f, 9f, 12f, 13f), d(12f, 16.5f, 2f)),
        "Edit" to listOf(c(4f, 20f, 4f, 16f, 15f, 5f, 19f, 9f, 8f, 20f), s(13f, 7f, 17f, 11f)),
        "MarkRead" to listOf(c(3f, 4f, 21f, 4f, 21f, 16f, 9f, 16f, 5f, 20f, 5f, 16f, 3f, 16f), s(8f, 10f, 11f, 13f, 16f, 8f)),
        "Chat" to listOf(c(3f, 4f, 21f, 4f, 21f, 16f, 9f, 16f, 5f, 20f, 5f, 16f, 3f, 16f), s(7f, 8f, 17f, 8f), s(7f, 12f, 13f, 12f)),
        "Plus" to listOf(s(12f, 4f, 12f, 20f), s(4f, 12f, 20f, 12f)),
        "ChevronEnd" to listOf(s(9f, 5f, 16f, 12f, 9f, 19f)),
        "Save" to listOf(s(12f, 3f, 12f, 15f), s(7f, 10f, 12f, 15f, 17f, 10f), s(4f, 16f, 4f, 20f, 20f, 20f, 20f, 16f)),
        "Retry" to listOf(s(19f, 9f, 15f, 5f, 9f, 5f, 5f, 9f, 5f, 15f, 9f, 19f, 15f, 19f, 19f, 15f), s(19f, 4f, 19f, 9f, 14f, 9f)),
        "Exit" to listOf(s(13f, 4f, 4f, 4f, 4f, 20f, 13f, 20f), s(10f, 12f, 20f, 12f), s(16f, 8f, 20f, 12f, 16f, 16f)),
    )

    private val cache = HashMap<String, ImageVector>()

    private fun vector(name: String): ImageVector = synchronized(cache) {
        cache.getOrPut(name) {
            val b = ImageVector.Builder("HudIcons.$name", GRID.dp, GRID.dp, GRID, GRID)
            for (sh in specs.getValue(name)) {
                val nodes = PathBuilder().apply {
                    val p = sh.p
                    moveTo(p[0], p[1])
                    var i = 2
                    while (i < p.size) { lineTo(p[i], p[i + 1]); i += 2 }
                    if (sh.closed) close()
                }.nodes
                if (sh.filled) {
                    b.addPath(nodes, fill = SolidColor(Color.Black))
                } else {
                    b.addPath(
                        nodes, stroke = SolidColor(Color.Black), strokeLineWidth = STROKE,
                        strokeLineCap = StrokeCap.Square, strokeLineJoin = StrokeJoin.Miter,
                    )
                }
            }
            b.build()
        }
    }

    internal fun shapesOf(icon: ImageVector): List<Shape> =
        specs[icon.name.removePrefix("HudIcons.")] ?: error("not a HudIcons icon: " + icon.name)
}

/** Draws a [HudIcons] icon into this DrawScope, scaled to the shorter side less [inset] on each edge. */
fun DrawScope.drawHudIcon(icon: ImageVector, color: Color, inset: Float = 0f) {
    val side = minOf(size.width, size.height) - inset * 2f
    if (side <= 0f) return
    val k = side / HudIcons.GRID
    val o = Offset((size.width - side) / 2f, (size.height - side) / 2f)
    for (sh in HudIcons.shapesOf(icon)) {
        val p = sh.p
        val path = Path()
        path.moveTo(p[0] * k + o.x, p[1] * k + o.y)
        var i = 2
        while (i < p.size) { path.lineTo(p[i] * k + o.x, p[i + 1] * k + o.y); i += 2 }
        if (sh.closed) path.close()
        if (sh.filled) drawPath(path, color, style = Fill)
        else drawPath(path, color, style = Stroke(HudIcons.STROKE * k, cap = StrokeCap.Square, join = StrokeJoin.Miter))
    }
}

/**
 * One HUD icon at [size] (24 dp by default), tinted [tint]. Decorative when [contentDescription] is null;
 * inside a button, leave it null and describe the button.
 */
@Composable
fun HudIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = CybrTheme.tokens.colors.cyan,
    size: Dp = HudIcons.GRID.dp,
) {
    val described = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription; role = Role.Image }
    } else Modifier
    Box(modifier.size(size).then(described).paint(rememberVectorPainter(icon), colorFilter = ColorFilter.tint(tint)))
}
