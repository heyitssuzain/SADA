package com.sada.audio.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Hand-drawn icon set. SADA intentionally does not use a generic icon pack: the line weight
 * and the few custom marks (wave, verified seal) belong to the product.
 */
object SadaIcons {

    private fun vector(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    private fun ImageVector.Builder.fill(block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
        path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero, pathBuilder = block)
    }

    private fun ImageVector.Builder.stroke(width: Float = 1.6f, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }

    val Home: ImageVector by lazy {
        vector("Home") {
            fill {
                moveTo(4f, 10.4f)
                lineTo(12f, 3.8f)
                lineTo(20f, 10.4f)
                lineTo(20f, 20f)
                lineTo(14.4f, 20f)
                lineTo(14.4f, 14.4f)
                lineTo(9.6f, 14.4f)
                lineTo(9.6f, 20f)
                lineTo(4f, 20f)
                close()
            }
        }
    }

    val Explore: ImageVector by lazy {
        vector("Explore") {
            stroke(1.6f) {
                moveTo(12f, 3f)
                arcToRelative(9f, 9f, 0f, true, false, 0f, 18f)
                arcToRelative(9f, 9f, 0f, true, false, 0f, -18f)
            }
            fill {
                moveTo(15.6f, 8.4f)
                lineTo(13.2f, 13.2f)
                lineTo(8.4f, 15.6f)
                lineTo(10.8f, 10.8f)
                close()
            }
        }
    }

    val Search: ImageVector by lazy {
        vector("Search") {
            stroke(1.7f) {
                moveTo(11f, 4.2f)
                arcToRelative(6.8f, 6.8f, 0f, true, false, 0f, 13.6f)
                arcToRelative(6.8f, 6.8f, 0f, true, false, 0f, -13.6f)
            }
            stroke(1.7f) {
                moveTo(16.1f, 16.1f)
                lineTo(20.4f, 20.4f)
            }
        }
    }

    val Library: ImageVector by lazy {
        vector("Library") {
            stroke(1.6f) {
                moveTo(6.2f, 4f)
                lineTo(17.8f, 4f)
                lineTo(17.8f, 20.2f)
                lineTo(12f, 16.2f)
                lineTo(6.2f, 20.2f)
                close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        vector("Settings") {
            stroke(1.6f) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
            }
            stroke(1.6f) {
                moveTo(4f, 17f)
                lineTo(20f, 17f)
            }
            fill {
                moveTo(9.4f, 5.1f)
                arcToRelative(1.9f, 1.9f, 0f, true, false, 0f, 3.8f)
                arcToRelative(1.9f, 1.9f, 0f, true, false, 0f, -3.8f)
            }
            fill {
                moveTo(15.4f, 15.1f)
                arcToRelative(1.9f, 1.9f, 0f, true, false, 0f, 3.8f)
                arcToRelative(1.9f, 1.9f, 0f, true, false, 0f, -3.8f)
            }
        }
    }

    val Play: ImageVector by lazy {
        vector("Play") {
            fill {
                moveTo(8f, 5.2f)
                lineTo(19.2f, 12f)
                lineTo(8f, 18.8f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        vector("Pause") {
            fill {
                moveTo(7f, 5f)
                lineTo(10f, 5f)
                lineTo(10f, 19f)
                lineTo(7f, 19f)
                close()
                moveTo(14f, 5f)
                lineTo(17f, 5f)
                lineTo(17f, 19f)
                lineTo(14f, 19f)
                close()
            }
        }
    }

    val Next: ImageVector by lazy {
        vector("Next") {
            fill {
                moveTo(6f, 5.2f)
                lineTo(15.2f, 12f)
                lineTo(6f, 18.8f)
                close()
                moveTo(16.8f, 5f)
                lineTo(19f, 5f)
                lineTo(19f, 19f)
                lineTo(16.8f, 19f)
                close()
            }
        }
    }

    val Previous: ImageVector by lazy {
        vector("Previous") {
            fill {
                moveTo(18f, 5.2f)
                lineTo(8.8f, 12f)
                lineTo(18f, 18.8f)
                close()
                moveTo(5f, 5f)
                lineTo(7.2f, 5f)
                lineTo(7.2f, 19f)
                lineTo(5f, 19f)
                close()
            }
        }
    }

    val Shuffle: ImageVector by lazy {
        vector("Shuffle") {
            stroke(1.6f) {
                moveTo(4f, 7f)
                lineTo(7.5f, 7f)
                lineTo(16.5f, 17f)
                lineTo(20f, 17f)
            }
            stroke(1.6f) {
                moveTo(4f, 17f)
                lineTo(7.5f, 17f)
                lineTo(10f, 14.2f)
            }
            stroke(1.6f) {
                moveTo(14.2f, 9.8f)
                lineTo(16.5f, 7f)
                lineTo(20f, 7f)
            }
            stroke(1.5f) {
                moveTo(17.6f, 4.6f)
                lineTo(20f, 7f)
                lineTo(17.6f, 9.4f)
            }
            stroke(1.5f) {
                moveTo(17.6f, 14.6f)
                lineTo(20f, 17f)
                lineTo(17.6f, 19.4f)
            }
        }
    }

    val Repeat: ImageVector by lazy {
        vector("Repeat") {
            stroke(1.6f) {
                moveTo(7f, 8.2f)
                lineTo(16.4f, 8.2f)
                arcToRelative(2.8f, 2.8f, 0f, false, true, 2.8f, 2.8f)
                lineTo(19.2f, 13.6f)
            }
            stroke(1.5f) {
                moveTo(9.6f, 5.8f)
                lineTo(7f, 8.2f)
                lineTo(9.6f, 10.6f)
            }
            stroke(1.6f) {
                moveTo(17f, 15.8f)
                lineTo(7.6f, 15.8f)
                arcToRelative(2.8f, 2.8f, 0f, false, true, -2.8f, -2.8f)
                lineTo(4.8f, 10.4f)
            }
            stroke(1.5f) {
                moveTo(14.4f, 18.2f)
                lineTo(17f, 15.8f)
                lineTo(14.4f, 13.4f)
            }
        }
    }

    val RepeatOne: ImageVector by lazy {
        vector("RepeatOne") {
            stroke(1.6f) {
                moveTo(7f, 8.2f)
                lineTo(16.4f, 8.2f)
                arcToRelative(2.8f, 2.8f, 0f, false, true, 2.8f, 2.8f)
                lineTo(19.2f, 13.6f)
            }
            stroke(1.5f) {
                moveTo(9.6f, 5.8f)
                lineTo(7f, 8.2f)
                lineTo(9.6f, 10.6f)
            }
            stroke(1.6f) {
                moveTo(17f, 15.8f)
                lineTo(7.6f, 15.8f)
                arcToRelative(2.8f, 2.8f, 0f, false, true, -2.8f, -2.8f)
                lineTo(4.8f, 10.4f)
            }
            stroke(1.5f) {
                moveTo(14.4f, 18.2f)
                lineTo(17f, 15.8f)
                lineTo(14.4f, 13.4f)
            }
            stroke(1.4f) {
                moveTo(11.2f, 10.4f)
                lineTo(12.4f, 9.6f)
                lineTo(12.4f, 14.4f)
            }
        }
    }

    val Heart: ImageVector by lazy {
        vector("Heart") {
            stroke(1.6f) {
                moveTo(12f, 19.6f)
                curveTo(9.6f, 17.8f, 4.2f, 14f, 4.2f, 9.4f)
                curveTo(4.2f, 6.6f, 6.3f, 4.6f, 8.7f, 4.6f)
                curveTo(10.3f, 4.6f, 11.4f, 5.5f, 12f, 6.5f)
                curveTo(12.6f, 5.5f, 13.7f, 4.6f, 15.3f, 4.6f)
                curveTo(17.7f, 4.6f, 19.8f, 6.6f, 19.8f, 9.4f)
                curveTo(19.8f, 14f, 14.4f, 17.8f, 12f, 19.6f)
                close()
            }
        }
    }

    val HeartFilled: ImageVector by lazy {
        vector("HeartFilled") {
            fill {
                moveTo(12f, 19.6f)
                curveTo(9.6f, 17.8f, 4.2f, 14f, 4.2f, 9.4f)
                curveTo(4.2f, 6.6f, 6.3f, 4.6f, 8.7f, 4.6f)
                curveTo(10.3f, 4.6f, 11.4f, 5.5f, 12f, 6.5f)
                curveTo(12.6f, 5.5f, 13.7f, 4.6f, 15.3f, 4.6f)
                curveTo(17.7f, 4.6f, 19.8f, 6.6f, 19.8f, 9.4f)
                curveTo(19.8f, 14f, 14.4f, 17.8f, 12f, 19.6f)
                close()
            }
        }
    }

    val Download: ImageVector by lazy {
        vector("Download") {
            stroke(1.6f) {
                moveTo(12f, 4.2f)
                lineTo(12f, 14.2f)
            }
            stroke(1.6f) {
                moveTo(7.8f, 10.2f)
                lineTo(12f, 14.4f)
                lineTo(16.2f, 10.2f)
            }
            stroke(1.6f) {
                moveTo(4.8f, 19.2f)
                lineTo(19.2f, 19.2f)
            }
        }
    }

    val DownloadDone: ImageVector by lazy {
        vector("DownloadDone") {
            stroke(1.6f) {
                moveTo(4.8f, 19.2f)
                lineTo(19.2f, 19.2f)
            }
            stroke(1.7f) {
                moveTo(6.5f, 10.4f)
                lineTo(10.6f, 14.5f)
                lineTo(18f, 6.6f)
            }
        }
    }

    val More: ImageVector by lazy {
        vector("More") {
            fill {
                moveTo(5.6f, 10.2f)
                arcToRelative(1.8f, 1.8f, 0f, true, false, 0f, 3.6f)
                arcToRelative(1.8f, 1.8f, 0f, true, false, 0f, -3.6f)
                moveTo(12f, 10.2f)
                arcToRelative(1.8f, 1.8f, 0f, true, false, 0f, 3.6f)
                arcToRelative(1.8f, 1.8f, 0f, true, false, 0f, -3.6f)
                moveTo(18.4f, 10.2f)
                arcToRelative(1.8f, 1.8f, 0f, true, false, 0f, 3.6f)
                arcToRelative(1.8f, 1.8f, 0f, true, false, 0f, -3.6f)
            }
        }
    }

    val Close: ImageVector by lazy {
        vector("Close") {
            stroke(1.7f) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        vector("ChevronDown") {
            stroke(1.7f) {
                moveTo(6f, 9.4f)
                lineTo(12f, 15.4f)
                lineTo(18f, 9.4f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        vector("ChevronLeft") {
            stroke(1.7f) {
                moveTo(14.6f, 5.6f)
                lineTo(8.6f, 12f)
                lineTo(14.6f, 18.4f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        vector("ChevronUp") {
            stroke(1.7f) {
                moveTo(6f, 14.6f)
                lineTo(12f, 8.6f)
                lineTo(18f, 14.6f)
            }
        }
    }

    val Check: ImageVector by lazy {
        vector("Check") {
            stroke(1.8f) {
                moveTo(5f, 12.4f)
                lineTo(9.6f, 17f)
                lineTo(19f, 6.8f)
            }
        }
    }

    val Queue: ImageVector by lazy {
        vector("Queue") {
            stroke(1.6f) {
                moveTo(4f, 6.5f)
                lineTo(14f, 6.5f)
                moveTo(4f, 12f)
                lineTo(14f, 12f)
                moveTo(4f, 17.5f)
                lineTo(10f, 17.5f)
            }
            fill {
                moveTo(16.4f, 13.2f)
                lineTo(21f, 16.4f)
                lineTo(16.4f, 19.6f)
                close()
            }
        }
    }

    val Plus: ImageVector by lazy {
        vector("Plus") {
            stroke(1.7f) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        vector("Trash") {
            stroke(1.6f) {
                moveTo(5f, 7f)
                lineTo(19f, 7f)
                moveTo(9.2f, 4.2f)
                lineTo(14.8f, 4.2f)
                moveTo(7.2f, 7f)
                lineTo(8.2f, 19.4f)
                lineTo(15.8f, 19.4f)
                lineTo(16.8f, 7f)
            }
            stroke(1.4f) {
                moveTo(10.4f, 10.4f)
                lineTo(10.9f, 16.2f)
                moveTo(13.6f, 10.4f)
                lineTo(13.1f, 16.2f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        vector("Edit") {
            stroke(1.6f) {
                moveTo(4.6f, 19.4f)
                lineTo(5.4f, 14.6f)
                lineTo(15.4f, 4.6f)
                lineTo(19.4f, 8.6f)
                lineTo(9.4f, 18.6f)
                close()
            }
            stroke(1.4f) {
                moveTo(13.4f, 6.6f)
                lineTo(17.4f, 10.6f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        vector("Lock") {
            stroke(1.6f) {
                moveTo(6.4f, 10.4f)
                lineTo(17.6f, 10.4f)
                lineTo(17.6f, 19.6f)
                lineTo(6.4f, 19.6f)
                close()
            }
            stroke(1.6f) {
                moveTo(8.8f, 10.4f)
                lineTo(8.8f, 8.2f)
                arcToRelative(3.2f, 3.2f, 0f, false, true, 6.4f, 0f)
                lineTo(15.2f, 10.4f)
            }
        }
    }

    val Globe: ImageVector by lazy {
        vector("Globe") {
            stroke(1.5f) {
                moveTo(12f, 3.4f)
                arcToRelative(8.6f, 8.6f, 0f, true, false, 0f, 17.2f)
                arcToRelative(8.6f, 8.6f, 0f, true, false, 0f, -17.2f)
            }
            stroke(1.4f) {
                moveTo(3.8f, 12f)
                lineTo(20.2f, 12f)
                moveTo(12f, 3.4f)
                curveTo(8.6f, 6.4f, 8.6f, 17.6f, 12f, 20.6f)
                curveTo(15.4f, 17.6f, 15.4f, 6.4f, 12f, 3.4f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        vector("Clock") {
            stroke(1.5f) {
                moveTo(12f, 3.6f)
                arcToRelative(8.4f, 8.4f, 0f, true, false, 0f, 16.8f)
                arcToRelative(8.4f, 8.4f, 0f, true, false, 0f, -16.8f)
            }
            stroke(1.5f) {
                moveTo(12f, 7.4f)
                lineTo(12f, 12.2f)
                lineTo(15.4f, 14.2f)
            }
        }
    }

    val Wave: ImageVector by lazy {
        vector("Wave") {
            stroke(1.7f) {
                moveTo(5f, 10f)
                lineTo(5f, 14f)
                moveTo(9f, 6.4f)
                lineTo(9f, 17.6f)
                moveTo(13f, 8.6f)
                lineTo(13f, 15.4f)
                moveTo(17f, 5.4f)
                lineTo(17f, 18.6f)
                moveTo(21f, 9.4f)
                lineTo(21f, 14.6f)
            }
        }
    }

    val Verified: ImageVector by lazy {
        vector("Verified") {
            stroke(1.5f) {
                moveTo(12f, 3.2f)
                curveTo(13.2f, 5.4f, 14.6f, 6.6f, 17f, 7f)
                curveTo(16.6f, 9.4f, 17.2f, 11f, 18.6f, 12.8f)
                curveTo(16.8f, 14.4f, 16f, 16f, 15.6f, 18.4f)
                curveTo(13.4f, 17.6f, 10.6f, 17.6f, 8.4f, 18.4f)
                curveTo(8f, 16f, 7.2f, 14.4f, 5.4f, 12.8f)
                curveTo(6.8f, 11f, 7.4f, 9.4f, 7f, 7f)
                curveTo(9.4f, 6.6f, 10.8f, 5.4f, 12f, 3.2f)
                close()
            }
            stroke(1.6f) {
                moveTo(8.8f, 12f)
                lineTo(11.2f, 14.4f)
                lineTo(15.4f, 9.6f)
            }
        }
    }

    val Speed: ImageVector by lazy {
        vector("Speed") {
            stroke(1.5f) {
                moveTo(4.4f, 17.4f)
                arcToRelative(8.4f, 8.4f, 0f, true, true, 15.2f, 0f)
            }
            stroke(1.6f) {
                moveTo(12f, 13.8f)
                lineTo(15.6f, 9.4f)
            }
            fill {
                moveTo(12f, 11.4f)
                arcToRelative(2.4f, 2.4f, 0f, true, false, 0f, 4.8f)
                arcToRelative(2.4f, 2.4f, 0f, true, false, 0f, -4.8f)
            }
        }
    }

    val Sleep: ImageVector by lazy {
        vector("Sleep") {
            stroke(1.5f) {
                moveTo(19.4f, 14.6f)
                curveTo(17.8f, 16f, 15.6f, 16.8f, 13.4f, 16.8f)
                curveTo(8.8f, 16.8f, 5f, 13f, 5f, 8.4f)
                curveTo(5f, 6.6f, 5.6f, 5f, 6.6f, 3.6f)
                curveTo(4.4f, 5f, 3.2f, 7.4f, 3.2f, 10.2f)
                curveTo(3.2f, 15.2f, 7.2f, 19.2f, 12.2f, 19.2f)
                curveTo(14.6f, 19.2f, 16.8f, 18.2f, 18.6f, 16.4f)
                close()
            }
        }
    }

    val Info: ImageVector by lazy {
        vector("Info") {
            stroke(1.5f) {
                moveTo(12f, 3.6f)
                arcToRelative(8.4f, 8.4f, 0f, true, false, 0f, 16.8f)
                arcToRelative(8.4f, 8.4f, 0f, true, false, 0f, -16.8f)
            }
            stroke(1.7f) {
                moveTo(12f, 10.8f)
                lineTo(12f, 16.4f)
            }
            fill {
                moveTo(10.4f, 7.4f)
                arcToRelative(1.6f, 1.6f, 0f, true, false, 3.2f, 0f)
                arcToRelative(1.6f, 1.6f, 0f, true, false, -3.2f, 0f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        vector("Shield") {
            stroke(1.5f) {
                moveTo(12f, 3.4f)
                lineTo(19.4f, 6.2f)
                lineTo(19.4f, 11.4f)
                curveTo(19.4f, 15.6f, 16.4f, 18.8f, 12f, 20.6f)
                curveTo(7.6f, 18.8f, 4.6f, 15.6f, 4.6f, 11.4f)
                lineTo(4.6f, 6.2f)
                close()
            }
            stroke(1.5f) {
                moveTo(8.8f, 11.8f)
                lineTo(11.2f, 14.2f)
                lineTo(15.4f, 9.4f)
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        vector("ArrowUp") {
            stroke(1.7f) {
                moveTo(12f, 19f)
                lineTo(12f, 5f)
                moveTo(6.4f, 10.6f)
                lineTo(12f, 5f)
                lineTo(17.6f, 10.6f)
            }
        }
    }

    val ArrowDown: ImageVector by lazy {
        vector("ArrowDown") {
            stroke(1.7f) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(6.4f, 13.4f)
                lineTo(12f, 19f)
                lineTo(17.6f, 13.4f)
            }
        }
    }
}
