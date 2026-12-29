package com.nathan.workspace.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import kotlin.math.min

/**
 * DESIGN.md v3.0 shape scale.
 *
 * Buttons and chips are pills because a pressable target should be recognizable at a
 * glance; cards and inputs take 16dp so filled fields read generous without going soft.
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),   // tooltips, inline code
    small = RoundedCornerShape(8.dp),        // chips
    medium = RoundedCornerShape(14.dp),      // nested cards, skeletons
    large = RoundedCornerShape(18.dp),       // cards, inputs, sheets
    extraLarge = RoundedCornerShape(24.dp)   // hero panels, dialogs
)

/** Pill geometry: buttons, filter chips, nav indicators. */
val FullPillShape = RoundedCornerShape(percent = 50)

/** Named radius shortcuts so screens never invent their own. */
object AppShapeTokens {
    val tooltip = RoundedCornerShape(6.dp)
    val chip = RoundedCornerShape(8.dp)
    val nestedCard = RoundedCornerShape(14.dp)
    val skeleton = RoundedCornerShape(14.dp)
    val card = RoundedCornerShape(18.dp)
    val input = RoundedCornerShape(14.dp)
    val hero = RoundedCornerShape(24.dp)
    val dialog = RoundedCornerShape(24.dp)
    val sheetTop = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val button = RoundedCornerShape(16.dp)
    val indicator = FullPillShape
}

/**
 * Expressive polygons (graphics-shapes) used for shape morphing: empty states, run
 * status chips and the loading indicator.
 *
 * Dulu memakai `MaterialShapes` dari material3 1.5.x (Cookie9Sided, Clover4Leaf,
 * SoftBurst, Sunny, Puffy, Flower) — dihapus saat downgrade ke compileSdk 36, karena
 * `MaterialShapes` hanya ada di 1.5.x yang menuntut compileSdk 37. Penggantinya
 * didefinisikan lokal di sini dengan `RoundedPolygon` dari graphics-shapes 1.1.0.
 *
 * Semua bentuk memakai 12 titik dengan radius per-titik, supaya dua bentuk apa pun
 * bisa di-morph satu sama lain (Morph butuh jumlah titik yang sama).
 */
object AppPolygons {
    private const val N = 12

    val idle: RoundedPolygon = RoundedPolygon(
        vertices = floatArrayOf(1f, 0.94f, 1f, 0.94f, 1f, 0.94f, 1f, 0.94f, 1f, 0.94f, 1f, 0.94f),
        rounding = CornerRounding(0.15f)
    )
    val success: RoundedPolygon = RoundedPolygon(
        vertices = floatArrayOf(1f, 0.55f, 0.55f, 1f, 0.55f, 0.55f, 1f, 0.55f, 0.55f, 1f, 0.55f, 0.55f),
        rounding = CornerRounding(0.35f)
    )
    val running: RoundedPolygon = RoundedPolygon(
        vertices = floatArrayOf(1f, 0.62f, 1f, 0.62f, 1f, 0.62f, 1f, 0.62f, 1f, 0.62f, 1f, 0.62f),
        rounding = CornerRounding(0.05f)
    )
    val failure: RoundedPolygon = RoundedPolygon(
        vertices = floatArrayOf(1f, 0.85f, 1f, 0.85f, 1f, 0.85f, 1f, 0.85f, 1f, 0.85f, 1f, 0.85f),
        rounding = CornerRounding(0.3f)
    )
    val export: RoundedPolygon = RoundedPolygon(
        numVertices = N,
        rounding = CornerRounding(0.5f)
    )
    val scan: RoundedPolygon = RoundedPolygon(
        vertices = floatArrayOf(1f, 0.7f, 1f, 0.7f, 1f, 0.7f, 1f, 0.7f, 1f, 0.7f, 1f, 0.7f),
        rounding = CornerRounding(0.25f)
    )

    /** Rotation set for loading indicators. */
    val loading: List<RoundedPolygon> = listOf(running, idle, success, failure, scan, export)
}

/** Turns an expressive polygon into a [Shape] — remembered across compositions. */
@Composable
fun RoundedPolygon.asShape(startAngle: Int = 0): Shape {
    val base = toPath()
    return object : Shape {
        override fun createOutline(
            size: Size,
            layoutDirection: LayoutDirection,
            density: Density
        ): Outline {
            val scale = min(size.width, size.height) / 2f
            // M = T * R * S: skala dulu, putar di titik pusat, lalu geser ke tengah kotak.
            val matrix = androidx.compose.ui.graphics.Matrix().apply {
                translate(size.width / 2f, size.height / 2f)
                if (startAngle != 0) rotateZ(startAngle.toFloat())
                scale(scale, scale)
            }
            val out = Path()
            out.addPath(base)
            out.transform(matrix)
            return Outline.Generic(out)
        }
    }
}

/**
 * Polygon → [Path], dulu `androidx.compose.material3.toPath` (material3 1.5.x).
 * Dibangun dari daftar kubik poligon; koordinat dalam ruang satuan berpusat di (0, 0).
 */
fun RoundedPolygon.toPath(): Path {
    val path = Path()
    val cubics = cubics
    if (cubics.isEmpty()) return path
    val first = cubics.first()
    path.moveTo(first.anchor0X, first.anchor0Y)
    for (cubic in cubics) {
        path.cubicTo(
            cubic.control0X, cubic.control0Y,
            cubic.control1X, cubic.control1Y,
            cubic.anchor1X, cubic.anchor1Y
        )
    }
    path.close()
    return path
}
