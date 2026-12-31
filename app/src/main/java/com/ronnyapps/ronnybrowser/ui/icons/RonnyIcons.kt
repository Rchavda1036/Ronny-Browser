package com.ronnyapps.ronnybrowser.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Uniform Lucide-inspired vector iconography for Ronny Browser.
 * Spec: 24dp viewport, 1.75f stroke width, Round cap & join, clean geometric proportions.
 */
object RonnyIcons {
    private const val STROKE = 1.75f
    private val Ink = SolidColor(Color.Black)

    private inline fun lucide(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = "Ronny.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    private fun ImageVector.Builder.stroke(block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = Ink,
            strokeLineWidth = STROKE,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero,
            pathBuilder = block
        )
    }

    val ArrowLeft: ImageVector by lazy {
        lucide("ArrowLeft") {
            stroke {
                moveTo(19f, 12f); lineTo(5f, 12f)
                moveTo(12f, 19f); lineTo(5f, 12f); lineTo(12f, 5f)
            }
        }
    }

    val ArrowRight: ImageVector by lazy {
        lucide("ArrowRight") {
            stroke {
                moveTo(5f, 12f); lineTo(19f, 12f)
                moveTo(12f, 5f); lineTo(19f, 12f); lineTo(12f, 19f)
            }
        }
    }

    val Home: ImageVector by lazy {
        lucide("Home") {
            stroke {
                moveTo(3f, 10f); lineTo(12f, 3f); lineTo(21f, 10f)
                moveTo(5f, 9f); lineTo(5f, 19f)
                quadTo(5f, 21f, 7f, 21f); lineTo(17f, 21f)
                quadTo(19f, 21f, 19f, 19f); lineTo(19f, 9f)
                moveTo(9f, 21f); lineTo(9f, 14f); lineTo(15f, 14f); lineTo(15f, 21f)
            }
        }
    }

    val Search: ImageVector by lazy {
        lucide("Search") {
            stroke {
                moveTo(18f, 11f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = true, 4f, 11f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = true, 18f, 11f)
                moveTo(20.5f, 20.5f); lineTo(16.1f, 16.1f)
            }
        }
    }

    val SlidersHorizontal: ImageVector by lazy {
        lucide("SlidersHorizontal") {
            stroke {
                moveTo(4f, 6f); lineTo(10f, 6f)
                moveTo(14f, 6f); lineTo(20f, 6f)
                moveTo(10f, 4f); lineTo(10f, 8f)
                moveTo(4f, 12f); lineTo(14f, 12f)
                moveTo(18f, 12f); lineTo(20f, 12f)
                moveTo(14f, 10f); lineTo(14f, 14f)
                moveTo(4f, 18f); lineTo(7f, 18f)
                moveTo(11f, 18f); lineTo(20f, 18f)
                moveTo(7f, 16f); lineTo(7f, 20f)
            }
        }
    }

    val Info: ImageVector by lazy {
        lucide("Info") {
            stroke {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 3f, 12f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                moveTo(12f, 16f); lineTo(12f, 11.5f)
                moveTo(12f, 8f); lineTo(12.01f, 8f)
            }
        }
    }

    val Download: ImageVector by lazy {
        lucide("Download") {
            stroke {
                moveTo(21f, 15f); lineTo(21f, 19f)
                quadTo(21f, 21f, 19f, 21f); lineTo(5f, 21f)
                quadTo(3f, 21f, 3f, 19f); lineTo(3f, 15f)
                moveTo(7f, 10f); lineTo(12f, 15f); lineTo(17f, 10f)
                moveTo(12f, 15f); lineTo(12f, 3f)
            }
        }
    }

    val Upload: ImageVector by lazy {
        lucide("Upload") {
            stroke {
                moveTo(21f, 15f); lineTo(21f, 19f)
                quadTo(21f, 21f, 19f, 21f); lineTo(5f, 21f)
                quadTo(3f, 21f, 3f, 19f); lineTo(3f, 15f)
                moveTo(17f, 8f); lineTo(12f, 3f); lineTo(7f, 8f)
                moveTo(12f, 3f); lineTo(12f, 15f)
            }
        }
    }

    val Pause: ImageVector by lazy {
        lucide("Pause") {
            stroke {
                moveTo(7f, 5f); lineTo(9.5f, 5f); lineTo(9.5f, 19f); lineTo(7f, 19f); close()
                moveTo(14.5f, 5f); lineTo(17f, 5f); lineTo(17f, 19f); lineTo(14.5f, 19f); close()
            }
        }
    }

    val Play: ImageVector by lazy {
        lucide("Play") {
            stroke {
                moveTo(7f, 4.5f); lineTo(19f, 12f); lineTo(7f, 19.5f); close()
            }
        }
    }

    val Bookmark: ImageVector by lazy {
        lucide("Bookmark") {
            stroke {
                moveTo(19f, 21f); lineTo(12f, 16f); lineTo(5f, 21f); lineTo(5f, 5f)
                quadTo(5f, 3f, 7f, 3f); lineTo(17f, 3f)
                quadTo(19f, 3f, 19f, 5f); close()
            }
        }
    }

    val BookmarkPlus: ImageVector by lazy {
        lucide("BookmarkPlus") {
            stroke {
                moveTo(19f, 21f); lineTo(12f, 16f); lineTo(5f, 21f); lineTo(5f, 5f)
                quadTo(5f, 3f, 7f, 3f); lineTo(17f, 3f)
                quadTo(19f, 3f, 19f, 5f); close()
                moveTo(12f, 7f); lineTo(12f, 12.5f)
                moveTo(9.25f, 9.75f); lineTo(14.75f, 9.75f)
            }
        }
    }

    val Tag: ImageVector by lazy {
        lucide("Tag") {
            stroke {
                moveTo(12.6f, 2.6f)
                quadTo(12f, 2f, 11.2f, 2f); lineTo(4f, 2f)
                quadTo(2f, 2f, 2f, 4f); lineTo(2f, 11.2f)
                quadTo(2f, 12f, 2.6f, 12.6f); lineTo(11.3f, 21.3f)
                quadTo(12.7f, 22.7f, 14.1f, 21.3f); lineTo(21.3f, 14.1f)
                quadTo(22.7f, 12.7f, 21.3f, 11.3f); close()
                moveTo(7.2f, 7.2f); lineTo(7.21f, 7.2f)
            }
        }
    }

    val Folder: ImageVector by lazy {
        lucide("Folder") {
            stroke {
                moveTo(3f, 7f)
                quadTo(3f, 5f, 5f, 5f); lineTo(9.5f, 5f); lineTo(11.5f, 7.5f); lineTo(19f, 7.5f)
                quadTo(21f, 7.5f, 21f, 9.5f); lineTo(21f, 17.5f)
                quadTo(21f, 19.5f, 19f, 19.5f); lineTo(5f, 19.5f)
                quadTo(3f, 19.5f, 3f, 17.5f); close()
            }
        }
    }

    val FolderPlus: ImageVector by lazy {
        lucide("FolderPlus") {
            stroke {
                moveTo(3f, 7f)
                quadTo(3f, 5f, 5f, 5f); lineTo(9.5f, 5f); lineTo(11.5f, 7.5f); lineTo(19f, 7.5f)
                quadTo(21f, 7.5f, 21f, 9.5f); lineTo(21f, 17.5f)
                quadTo(21f, 19.5f, 19f, 19.5f); lineTo(5f, 19.5f)
                quadTo(3f, 19.5f, 3f, 17.5f); close()
                moveTo(12f, 11f); lineTo(12f, 16f)
                moveTo(9.5f, 13.5f); lineTo(14.5f, 13.5f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        lucide("Lock") {
            stroke {
                moveTo(5f, 11f); lineTo(19f, 11f)
                quadTo(20.5f, 11f, 20.5f, 12.5f); lineTo(20.5f, 19.5f)
                quadTo(20.5f, 21f, 19f, 21f); lineTo(5f, 21f)
                quadTo(3.5f, 21f, 3.5f, 19.5f); lineTo(3.5f, 12.5f)
                quadTo(3.5f, 11f, 5f, 11f); close()
                moveTo(7.5f, 11f); lineTo(7.5f, 7.5f)
                arcTo(4.5f, 4.5f, 0f, false, true, 16.5f, 7.5f); lineTo(16.5f, 11f)
            }
        }
    }

    val Unlock: ImageVector by lazy {
        lucide("Unlock") {
            stroke {
                moveTo(5f, 11f); lineTo(19f, 11f)
                quadTo(20.5f, 11f, 20.5f, 12.5f); lineTo(20.5f, 19.5f)
                quadTo(20.5f, 21f, 19f, 21f); lineTo(5f, 21f)
                quadTo(3.5f, 21f, 3.5f, 19.5f); lineTo(3.5f, 12.5f)
                quadTo(3.5f, 11f, 5f, 11f); close()
                moveTo(7.5f, 11f); lineTo(7.5f, 7.5f)
                arcTo(4.5f, 4.5f, 0f, false, true, 16f, 5.2f)
            }
        }
    }

    val RotateCw: ImageVector by lazy {
        lucide("RotateCw") {
            stroke {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 18.3f, 5.6f)
                lineTo(21f, 8.2f)
                moveTo(21f, 3f); lineTo(21f, 8.2f); lineTo(15.8f, 8.2f)
            }
        }
    }

    val Gauge: ImageVector by lazy {
        lucide("Gauge") {
            stroke {
                moveTo(12f, 14f); lineTo(16f, 9.5f)
                moveTo(3.6f, 17.5f)
                arcTo(9.5f, 9.5f, 0f, true, true, 20.4f, 17.5f)
            }
        }
    }

    val Settings: ImageVector get() = Cog

    // Precision balanced gear (all coordinates safely inside 2..22 viewport)
    val Cog: ImageVector by lazy {
        lucide("Cog") {
            stroke {
                moveTo(15f, 12f)
                arcTo(3f, 3f, 0f, true, true, 9f, 12f)
                arcTo(3f, 3f, 0f, true, true, 15f, 12f)
                moveTo(12f, 2.5f); lineTo(12f, 5f)
                moveTo(12f, 19f); lineTo(12f, 21.5f)
                moveTo(2.5f, 12f); lineTo(5f, 12f)
                moveTo(19f, 12f); lineTo(21.5f, 12f)
                moveTo(5.3f, 5.3f); lineTo(7.1f, 7.1f)
                moveTo(16.9f, 16.9f); lineTo(18.7f, 18.7f)
                moveTo(18.7f, 5.3f); lineTo(16.9f, 7.1f)
                moveTo(7.1f, 16.9f); lineTo(5.3f, 18.7f)
                moveTo(19f, 12f)
                arcTo(7f, 7f, 0f, true, true, 5f, 12f)
                arcTo(7f, 7f, 0f, true, true, 19f, 12f)
            }
        }
    }

    val Share: ImageVector by lazy {
        lucide("Share") {
            stroke {
                moveTo(12f, 3f); lineTo(12f, 15f)
                moveTo(8f, 7f); lineTo(12f, 3f); lineTo(16f, 7f)
                moveTo(4f, 13f); lineTo(4f, 19f)
                quadTo(4f, 21f, 6f, 21f); lineTo(18f, 21f)
                quadTo(20f, 21f, 20f, 19f); lineTo(20f, 13f)
            }
        }
    }

    val Close: ImageVector by lazy {
        lucide("Close") {
            stroke {
                moveTo(18f, 6f); lineTo(6f, 18f)
                moveTo(6f, 6f); lineTo(18f, 18f)
            }
        }
    }

    val Check: ImageVector by lazy {
        lucide("Check") {
            stroke {
                moveTo(20f, 6.5f); lineTo(9.2f, 17.3f); lineTo(4f, 12.1f)
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        lucide("CheckCircle") {
            stroke {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 3f, 12f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                moveTo(8.5f, 12.3f); lineTo(11f, 14.8f); lineTo(15.8f, 9.6f)
            }
        }
    }

    val Copy: ImageVector by lazy {
        lucide("Copy") {
            stroke {
                moveTo(10f, 9f); lineTo(19f, 9f)
                quadTo(20.5f, 9f, 20.5f, 10.5f); lineTo(20.5f, 19.5f)
                quadTo(20.5f, 21f, 19f, 21f); lineTo(10f, 21f)
                quadTo(8.5f, 21f, 8.5f, 19.5f); lineTo(8.5f, 10.5f)
                quadTo(8.5f, 9f, 10f, 9f); close()
                moveTo(5f, 15f); lineTo(4.5f, 15f)
                quadTo(3f, 15f, 3f, 13.5f); lineTo(3f, 4.5f)
                quadTo(3f, 3f, 4.5f, 3f); lineTo(13.5f, 3f)
                quadTo(15f, 3f, 15f, 4.5f); lineTo(15f, 5f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        lucide("Plus") {
            stroke {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        lucide("Trash") {
            stroke {
                moveTo(3.5f, 6.5f); lineTo(20.5f, 6.5f)
                moveTo(9f, 6.5f); lineTo(9f, 4.5f)
                quadTo(9f, 3.5f, 10f, 3.5f); lineTo(14f, 3.5f)
                quadTo(15f, 3.5f, 15f, 4.5f); lineTo(15f, 6.5f)
                moveTo(6f, 6.5f); lineTo(7f, 19f)
                quadTo(7.2f, 20.5f, 8.8f, 20.5f); lineTo(15.2f, 20.5f)
                quadTo(16.8f, 20.5f, 17f, 19f); lineTo(18f, 6.5f)
                moveTo(10f, 11f); lineTo(10f, 16.5f)
                moveTo(14f, 11f); lineTo(14f, 16.5f)
            }
        }
    }

    val History: ImageVector by lazy {
        lucide("History") {
            stroke {
                moveTo(3.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, true, false, 6f, 6f); lineTo(3f, 9f)
                moveTo(3f, 4.5f); lineTo(3f, 9f); lineTo(7.5f, 9f)
                moveTo(12f, 7.5f); lineTo(12f, 12f); lineTo(15f, 14f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        lucide("Shield") {
            stroke {
                moveTo(12f, 21f)
                curveTo(16.5f, 18.8f, 20f, 15.6f, 20f, 11.2f)
                lineTo(20f, 5.2f); lineTo(12f, 2.5f); lineTo(4f, 5.2f); lineTo(4f, 11.2f)
                curveTo(4f, 15.6f, 7.5f, 18.8f, 12f, 21f); close()
            }
        }
    }

    val ShieldFilled: ImageVector by lazy {
        lucide("ShieldFilled") {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 21.2f)
                curveTo(16.7f, 19f, 20.2f, 15.7f, 20.2f, 11.2f)
                lineTo(20.2f, 5.1f); lineTo(12f, 2.3f); lineTo(3.8f, 5.1f); lineTo(3.8f, 11.2f)
                curveTo(3.8f, 15.7f, 7.3f, 19f, 12f, 21.2f); close()
            }
        }
    }

    val ShieldOff: ImageVector by lazy {
        lucide("ShieldOff") {
            stroke {
                moveTo(19.7f, 14f)
                curveTo(19.9f, 13.1f, 20f, 12.2f, 20f, 11.2f)
                lineTo(20f, 5.2f); lineTo(12f, 2.5f); lineTo(8.5f, 3.7f)
                moveTo(4.7f, 5.0f); lineTo(4f, 5.2f); lineTo(4f, 11.2f)
                curveTo(4f, 15.6f, 7.5f, 18.8f, 12f, 21f)
                curveTo(14.3f, 19.9f, 16.4f, 18.5f, 17.8f, 16.8f)
                moveTo(3f, 3f); lineTo(21f, 21f)
            }
        }
    }

    val Clipboard: ImageVector by lazy {
        lucide("Clipboard") {
            stroke {
                moveTo(9f, 4f); lineTo(15f, 4f)
                quadTo(16f, 4f, 16f, 5f); lineTo(16f, 6f)
                quadTo(16f, 7f, 15f, 7f); lineTo(9f, 7f)
                quadTo(8f, 7f, 8f, 6f); lineTo(8f, 5f)
                quadTo(8f, 4f, 9f, 4f); close()
                moveTo(16f, 5.5f); lineTo(18f, 5.5f)
                quadTo(19.5f, 5.5f, 19.5f, 7f); lineTo(19.5f, 19.5f)
                quadTo(19.5f, 21f, 18f, 21f); lineTo(6f, 21f)
                quadTo(4.5f, 21f, 4.5f, 19.5f); lineTo(4.5f, 7f)
                quadTo(4.5f, 5.5f, 6f, 5.5f); lineTo(8f, 5.5f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        lucide("Moon") {
            stroke {
                moveTo(20.2f, 14.5f)
                arcTo(8.2f, 8.2f, 0f, true, true, 9.5f, 3.8f)
                arcTo(6.5f, 6.5f, 0f, false, false, 20.2f, 14.5f); close()
            }
        }
    }

    val Monitor: ImageVector by lazy {
        lucide("Monitor") {
            stroke {
                moveTo(4f, 4f); lineTo(20f, 4f)
                quadTo(21.5f, 4f, 21.5f, 5.5f); lineTo(21.5f, 15f)
                quadTo(21.5f, 16.5f, 20f, 16.5f); lineTo(4f, 16.5f)
                quadTo(2.5f, 16.5f, 2.5f, 15f); lineTo(2.5f, 5.5f)
                quadTo(2.5f, 4f, 4f, 4f); close()
                moveTo(8.5f, 20.5f); lineTo(15.5f, 20.5f)
                moveTo(12f, 16.5f); lineTo(12f, 20.5f)
            }
        }
    }

    val Palette: ImageVector by lazy {
        lucide("Palette") {
            stroke {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, false, 16.8f, 19.6f)
                quadTo(18f, 18.8f, 17f, 17.5f)
                lineTo(15.8f, 16f)
                quadTo(15f, 14.8f, 16.5f, 14.8f); lineTo(18.8f, 14.8f)
                quadTo(21f, 14.8f, 21f, 12.2f)
                arcTo(9f, 9f, 0f, false, false, 12f, 3f)
                moveTo(7.5f, 11.5f); lineTo(7.51f, 11.5f)
                moveTo(10f, 7.8f); lineTo(10.01f, 7.8f)
                moveTo(14.5f, 7.8f); lineTo(14.51f, 7.8f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        lucide("Eye") {
            stroke {
                moveTo(2.5f, 12f)
                curveTo(5.2f, 6.8f, 8.8f, 5f, 12f, 5f)
                curveTo(15.2f, 5f, 18.8f, 6.8f, 21.5f, 12f)
                curveTo(18.8f, 17.2f, 15.2f, 19f, 12f, 19f)
                curveTo(8.8f, 19f, 5.2f, 17.2f, 2.5f, 12f); close()
                moveTo(15f, 12f)
                arcTo(3f, 3f, 0f, true, true, 9f, 12f)
                arcTo(3f, 3f, 0f, true, true, 15f, 12f)
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        lucide("EyeOff") {
            stroke {
                moveTo(4f, 4f); lineTo(20f, 20f)
                moveTo(9.9f, 9.9f)
                arcTo(3f, 3f, 0f, false, false, 14.1f, 14.1f)
                moveTo(10.6f, 5.1f)
                curveTo(11f, 5f, 11.5f, 5f, 12f, 5f)
                curveTo(15.2f, 5f, 18.8f, 6.8f, 21.5f, 12f)
                curveTo(20.6f, 13.7f, 19.6f, 15.1f, 18.4f, 16.2f)
                moveTo(6.2f, 7.6f)
                curveTo(4.7f, 8.8f, 3.5f, 10.3f, 2.5f, 12f)
                curveTo(5.2f, 17.2f, 8.8f, 19f, 12f, 19f)
                curveTo(13.5f, 19f, 15f, 18.6f, 16.3f, 17.8f)
            }
        }
    }

    val Video: ImageVector by lazy {
        lucide("Video") {
            stroke {
                moveTo(4f, 6.5f); lineTo(14f, 6.5f)
                quadTo(15.5f, 6.5f, 15.5f, 8f); lineTo(15.5f, 16f)
                quadTo(15.5f, 17.5f, 14f, 17.5f); lineTo(4f, 17.5f)
                quadTo(2.5f, 17.5f, 2.5f, 16f); lineTo(2.5f, 8f)
                quadTo(2.5f, 6.5f, 4f, 6.5f); close()
                moveTo(15.5f, 10.2f); lineTo(21.2f, 7f); lineTo(21.2f, 17f); lineTo(15.5f, 13.8f)
            }
        }
    }

    val ArrowUpDown: ImageVector by lazy {
        lucide("ArrowUpDown") {
            stroke {
                moveTo(7f, 4f); lineTo(7f, 20f)
                moveTo(3.5f, 7.5f); lineTo(7f, 4f); lineTo(10.5f, 7.5f)
                moveTo(17f, 20f); lineTo(17f, 4f)
                moveTo(13.5f, 16.5f); lineTo(17f, 20f); lineTo(20.5f, 16.5f)
            }
        }
    }

    val Maximize: ImageVector by lazy {
        lucide("Maximize") {
            stroke {
                moveTo(8f, 3.5f); lineTo(5f, 3.5f)
                quadTo(3.5f, 3.5f, 3.5f, 5f); lineTo(3.5f, 8f)
                moveTo(16f, 3.5f); lineTo(19f, 3.5f)
                quadTo(20.5f, 3.5f, 20.5f, 5f); lineTo(20.5f, 8f)
                moveTo(8f, 20.5f); lineTo(5f, 20.5f)
                quadTo(3.5f, 20.5f, 3.5f, 19f); lineTo(3.5f, 16f)
                moveTo(16f, 20.5f); lineTo(19f, 20.5f)
                quadTo(20.5f, 20.5f, 20.5f, 19f); lineTo(20.5f, 16f)
            }
        }
    }

    val Headphones: ImageVector by lazy {
        lucide("Headphones") {
            stroke {
                moveTo(3.5f, 14f); lineTo(3.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, false, true, 20.5f, 12f); lineTo(20.5f, 14f)
                moveTo(3.5f, 14.5f); lineTo(6f, 14.5f)
                quadTo(7.2f, 14.5f, 7.2f, 15.7f); lineTo(7.2f, 19f)
                quadTo(7.2f, 20.2f, 6f, 20.2f); lineTo(4.7f, 20.2f)
                quadTo(3.5f, 20.2f, 3.5f, 19f); close()
                moveTo(18f, 14.5f); lineTo(20.5f, 14.5f); lineTo(20.5f, 19f)
                quadTo(20.5f, 20.2f, 19.3f, 20.2f); lineTo(18f, 20.2f)
                quadTo(16.8f, 20.2f, 16.8f, 19f); lineTo(16.8f, 15.7f)
                quadTo(16.8f, 14.5f, 18f, 14.5f); close()
            }
        }
    }

    val PictureInPicture: ImageVector by lazy {
        lucide("PictureInPicture") {
            stroke {
                moveTo(3.5f, 5f); lineTo(20.5f, 5f)
                quadTo(21.5f, 5f, 21.5f, 6f); lineTo(21.5f, 18f)
                quadTo(21.5f, 19f, 20.5f, 19f); lineTo(3.5f, 19f)
                quadTo(2.5f, 19f, 2.5f, 18f); lineTo(2.5f, 6f)
                quadTo(2.5f, 5f, 3.5f, 5f); close()
                moveTo(13f, 12.5f); lineTo(18.5f, 12.5f); lineTo(18.5f, 16.5f); lineTo(13f, 16.5f); close()
            }
        }
    }

    val Filter: ImageVector by lazy {
        lucide("Filter") {
            stroke {
                moveTo(3.5f, 5f); lineTo(20.5f, 5f); lineTo(14f, 12.6f)
                lineTo(14f, 18.8f); lineTo(10f, 20.5f); lineTo(10f, 12.6f); close()
            }
        }
    }

    val Star: ImageVector by lazy {
        lucide("Star") {
            stroke {
                moveTo(12f, 3f); lineTo(14.8f, 8.7f); lineTo(21f, 9.6f)
                lineTo(16.5f, 14f); lineTo(17.6f, 20.2f); lineTo(12f, 17.2f)
                lineTo(6.4f, 20.2f); lineTo(7.5f, 14f); lineTo(3f, 9.6f)
                lineTo(9.2f, 8.7f); close()
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        lucide("ChevronUp") {
            stroke { moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f) }
        }
    }

    val ChevronDown: ImageVector by lazy {
        lucide("ChevronDown") {
            stroke { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
        }
    }
}
