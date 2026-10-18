package com.nathan.workspace.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Shapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon

/**
 * DESIGN.md v3.0 shape scale.
 *
 * Buttons and chips are pills because a pressable target should be recognizable at a
 * glance; cards and inputs take 16dp so filled fields read generous without going soft.
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),   // tooltips, inline code
    small = RoundedCornerShape(8.dp),        // chips
    medium = RoundedCornerShape(12.dp),      // nested cards, skeletons
    large = RoundedCornerShape(16.dp),       // cards, inputs, sheets
    extraLarge = RoundedCornerShape(28.dp)   // hero panels, dialogs
)

/** Pill geometry: buttons, filter chips, nav indicators. */
val FullPillShape = RoundedCornerShape(percent = 50)

/** Named radius shortcuts so screens never invent their own. */
object AppShapeTokens {
    val tooltip = RoundedCornerShape(4.dp)
    val chip = RoundedCornerShape(8.dp)
    val nestedCard = RoundedCornerShape(12.dp)
    val skeleton = RoundedCornerShape(12.dp)
    val card = RoundedCornerShape(16.dp)
    val input = RoundedCornerShape(16.dp)
    val hero = RoundedCornerShape(28.dp)
    val dialog = RoundedCornerShape(28.dp)
    val sheetTop = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val button = FullPillShape
    val indicator = FullPillShape
}

/**
 * Expressive polygons (graphics-shapes) used for shape morphing: empty states, run
 * status chips and the loading indicator. They all share a normalized point count so
 * any two of them can be morphed into each other.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object AppPolygons {
    val idle: RoundedPolygon = MaterialShapes.Cookie9Sided
    val success: RoundedPolygon = MaterialShapes.Clover4Leaf
    val running: RoundedPolygon = MaterialShapes.SoftBurst
    val failure: RoundedPolygon = MaterialShapes.Sunny
    val export: RoundedPolygon = MaterialShapes.Puffy
    val scan: RoundedPolygon = MaterialShapes.Flower

    /** Rotation set for expressive loading indicators. */
    val loading: List<RoundedPolygon> = listOf(
        MaterialShapes.SoftBurst,
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.Sunny,
        MaterialShapes.Flower,
        MaterialShapes.Puffy
    )
}

/** Turns an expressive polygon into a [Shape] — remembered across compositions. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RoundedPolygon.asShape(startAngle: Int = 0): Shape = toShape(startAngle)
