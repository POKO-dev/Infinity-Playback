/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package chromahub.rhythm.app.shared.presentation.components.common

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import chromahub.rhythm.app.shared.data.model.AppSettings

/**
 * Enum for shape targets that can be customized with expressive shapes
 */
enum class ExpressiveShapeTarget {
    ALBUM_ART,
    PLAYER_ART,
    SONG_ART,
    PLAYLIST_ART,
    ARTIST_ART,
    PLAYER_CONTROLS,
    MINI_PLAYER
}

/**
 * Extension function to convert RoundedPolygon to a Compose Shape
 */
fun RoundedPolygon.toComposeShape(): Shape {
    return object : Shape {
        override fun createOutline(
            size: Size,
            layoutDirection: LayoutDirection,
            density: Density
        ): Outline {
            val path = this@toComposeShape.toPath().asComposePath()

            // Scale and center the path to fit the target size.
            // MaterialShapes polygons are not guaranteed to be in [-1, 1] space, so
            // derive scaling from actual path bounds to avoid under-sizing.
            val bounds = path.getBounds()
            val matrix = Matrix()

            // Use non-uniform scaling so wide/tall shapes (e.g. Pill/Oval/Arch) still
            // reach the container edges and don't look "too small" when used in square slots.
            val scaleX = size.width / (bounds.width.takeIf { it > 0f } ?: 1f)
            val scaleY = size.height / (bounds.height.takeIf { it > 0f } ?: 1f)

            val scaledWidth = bounds.width * scaleX
            val scaledHeight = bounds.height * scaleY
            val translateX = (size.width - scaledWidth) / 2f - bounds.left * scaleX
            val translateY = (size.height - scaledHeight) / 2f - bounds.top * scaleY

            // Scale first, then translate in unscaled space.
            matrix.scale(scaleX, scaleY)
            matrix.translate(translateX / scaleX, translateY / scaleY)

            val scaledPath = Path()
            scaledPath.addPath(path)
            scaledPath.transform(matrix)

            return Outline.Generic(scaledPath)
        }
    }
}

/**
 * Get the MaterialShapes RoundedPolygon for a given shape ID
 */
private fun getShapeById(shapeId: String): RoundedPolygon? {
    return when (shapeId) {
        "CIRCLE", "OVAL" -> MaterialShapes.Circle
        "PILL" -> MaterialShapes.Pill
        else -> MaterialShapes.Square
    }
}

/**
 * Get the generous Infinity Rebound default shape for a given target
 */
private fun getDefaultShapeForTarget(target: ExpressiveShapeTarget): Shape {
    return when (target) {
        ExpressiveShapeTarget.ALBUM_ART -> RoundedCornerShape(18.dp)
        ExpressiveShapeTarget.PLAYER_ART -> RoundedCornerShape(26.dp)
        ExpressiveShapeTarget.SONG_ART -> RoundedCornerShape(14.dp)
        ExpressiveShapeTarget.PLAYLIST_ART -> RoundedCornerShape(18.dp)
        ExpressiveShapeTarget.ARTIST_ART -> CircleShape
        ExpressiveShapeTarget.PLAYER_CONTROLS -> RoundedCornerShape(18.dp)
        ExpressiveShapeTarget.MINI_PLAYER -> RoundedCornerShape(26.dp)
    }
}

/**
 * Composable function to get the appropriate shape for a target.
 * Returns an expressive MaterialShape if enabled and configured, otherwise returns the default shape.
 * 
 * @param target The ExpressiveShapeTarget to get the shape for
 * @param fallbackShape Optional fallback shape if no expressive shape is configured
 * @return The configured Shape for the target
 */
@Composable
fun rememberExpressiveShapeFor(
    target: ExpressiveShapeTarget,
    fallbackShape: Shape? = null
): Shape {
    val context = LocalContext.current
    val appSettings = remember { AppSettings.getInstance(context) }
    
    val expressiveShapesEnabled by appSettings.expressiveShapesEnabled.collectAsState()
    
    val shapeId = when (target) {
        ExpressiveShapeTarget.ALBUM_ART -> appSettings.expressiveShapeAlbumArt.collectAsState().value
        ExpressiveShapeTarget.PLAYER_ART -> appSettings.expressiveShapePlayerArt.collectAsState().value
        ExpressiveShapeTarget.SONG_ART -> appSettings.expressiveShapeSongArt.collectAsState().value
        ExpressiveShapeTarget.PLAYLIST_ART -> appSettings.expressiveShapePlaylistArt.collectAsState().value
        ExpressiveShapeTarget.ARTIST_ART -> appSettings.expressiveShapeArtistArt.collectAsState().value
        ExpressiveShapeTarget.PLAYER_CONTROLS -> appSettings.expressiveShapePlayerControls.collectAsState().value
        ExpressiveShapeTarget.MINI_PLAYER -> appSettings.expressiveShapeMiniPlayer.collectAsState().value
    }
    
    return remember(expressiveShapesEnabled, shapeId, fallbackShape, target) {
        if (!expressiveShapesEnabled) {
            getDefaultShapeForTarget(target)
        } else {
            getDefaultShapeForTarget(target)
        }
    }
}

/**
 * Composable function to get expressive shape directly from a shape ID string
 * 
 * @param shapeId The string ID of the shape (e.g., "FLOWER", "HEART")
 * @param fallbackShape Fallback shape if the ID is not recognized
 * @return The configured Shape
 */
@Composable
fun rememberExpressiveShape(
    shapeId: String,
    fallbackShape: Shape = CircleShape
): Shape {
    return remember(shapeId, fallbackShape) {
        when (shapeId) {
            "CIRCLE", "OVAL", "PILL" -> CircleShape
            else -> if (fallbackShape === CircleShape) CircleShape else RoundedCornerShape(14.dp)
        }
    }
}

/**
 * Object containing static helpers for non-composable contexts
 */
object ExpressiveShapeProvider {
    /**
     * Get a Compose Shape from a MaterialShapes RoundedPolygon
     */
    fun getShape(roundedPolygon: RoundedPolygon): Shape {
        return roundedPolygon.toComposeShape()
    }
    
    /**
     * Get a Compose Shape from a shape ID
     */
    fun getPolygonById(shapeId: String): RoundedPolygon? =
        chromahub.rhythm.app.shared.presentation.components.common.getShapeById(shapeId)

    fun getShapeById(shapeId: String, fallback: Shape = RoundedCornerShape(18.dp)): Shape {
        return when (shapeId) {
            "CIRCLE", "OVAL", "PILL" -> CircleShape
            else -> fallback
        }
    }
    
    /**
     * Check if a given shape ID is valid
     */
    fun isValidShapeId(shapeId: String): Boolean {
        return shapeId in getAllShapeIds()
    }
    
    /**
     * Clean Infinity Rebound shape set only (no cookie/clover/flower shapes).
     */
    fun getAllShapeIds(): List<String> {
        return listOf("CIRCLE", "PILL", "SQUARE")
    }
}
