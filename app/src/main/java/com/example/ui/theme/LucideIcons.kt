package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Refined thin-stroke Lucide-style line icons (24dp viewport, 1.75f stroke, round caps & joins)
 * designed for a Japanese Graphic Techo & Stationery aesthetic.
 */
object LucideIcons {
    private val stroke = SolidColor(Color.Black)
    private const val STROKE_WIDTH = 1.75f

    private inline fun lucideIcon(
        name: String,
        autoMirror: Boolean = false,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(
        pathData: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit
    ) {
        path(
            fill = null,
            fillAlpha = 1f,
            stroke = stroke,
            strokeAlpha = 1f,
            strokeLineWidth = STROKE_WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            strokeLineMiter = 4f,
            pathFillType = PathFillType.NonZero,
            pathBuilder = pathData
        )
    }

    val Plus: ImageVector by lazy {
        lucideIcon("LucidePlus") {
            strokePath {
                moveTo(5f, 12f)
                horizontalLineTo(19f)
                moveTo(12f, 5f)
                verticalLineTo(19f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        lucideIcon("LucideMinus") {
            strokePath {
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val Check: ImageVector by lazy {
        lucideIcon("LucideCheck") {
            strokePath {
                moveTo(20f, 6f)
                lineTo(9f, 17f)
                lineTo(4f, 12f)
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        lucideIcon("LucideCheckCircle") {
            strokePath {
                moveTo(22f, 11.08f)
                verticalLineTo(12f)
                arcToRelative(10f, 10f, 0f, true, true, -5.93f, -9.14f)
                moveTo(9f, 11f)
                lineTo(12f, 14f)
                lineTo(22f, 4f)
            }
        }
    }

    val X: ImageVector by lazy {
        lucideIcon("LucideX") {
            strokePath {
                moveTo(18f, 6f)
                lineTo(6f, 18f)
                moveTo(6f, 6f)
                lineTo(18f, 18f)
            }
        }
    }

    val Search: ImageVector by lazy {
        lucideIcon("LucideSearch") {
            strokePath {
                moveTo(19f, 11f)
                arcToRelative(8f, 8f, 0f, true, true, -16f, 0f)
                arcToRelative(8f, 8f, 0f, true, true, 16f, 0f)
                close()
                moveTo(21f, 21f)
                lineTo(16.65f, 16.65f)
            }
        }
    }

    val Pencil: ImageVector by lazy {
        lucideIcon("LucidePencil") {
            strokePath {
                moveTo(17f, 3f)
                arcToRelative(2.85f, 2.83f, 0f, true, true, 4f, 4f)
                lineTo(7.5f, 20.5f)
                lineTo(2f, 22f)
                lineTo(3.5f, 16.5f)
                close()
                moveTo(15f, 5f)
                lineTo(19f, 9f)
            }
        }
    }

    val Trash2: ImageVector by lazy {
        lucideIcon("LucideTrash2") {
            strokePath {
                moveTo(3f, 6f)
                horizontalLineTo(21f)
                moveTo(19f, 6f)
                verticalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(7f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(6f)
                moveTo(8f, 6f)
                verticalLineTo(4f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineTo(14f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(6f)
                moveTo(10f, 11f)
                verticalLineTo(17f)
                moveTo(14f, 11f)
                verticalLineTo(17f)
            }
        }
    }

    val Eraser: ImageVector by lazy {
        lucideIcon("LucideEraser") {
            strokePath {
                moveTo(7f, 21f)
                horizontalLineTo(21f)
                moveTo(5.2f, 12.2f)
                lineTo(13.2f, 4.2f)
                arcToRelative(2.12f, 2.12f, 0f, false, true, 3f, 0f)
                lineTo(19.8f, 7.8f)
                arcToRelative(2.12f, 2.12f, 0f, false, true, 0f, 3f)
                lineTo(10.6f, 20f)
                arcToRelative(2f, 2f, 0f, false, true, -1.4f, 0.6f)
                horizontalLineTo(5.8f)
                arcToRelative(2f, 2f, 0f, false, true, -1.4f, -0.6f)
                lineTo(2.6f, 18.2f)
                arcToRelative(2.12f, 2.12f, 0f, false, true, 0f, -3f)
                close()
                moveTo(8.5f, 8.9f)
                lineTo(15.1f, 15.5f)
            }
        }
    }

    val ShoppingBag: ImageVector by lazy {
        lucideIcon("LucideShoppingBag") {
            strokePath {
                moveTo(6f, 2f)
                lineTo(3f, 6f)
                verticalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
                horizontalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, -2f)
                verticalLineTo(6f)
                lineTo(18f, 2f)
                close()
                moveTo(3f, 6f)
                horizontalLineTo(21f)
                moveTo(16f, 10f)
                arcToRelative(4f, 4f, 0f, false, true, -8f, 0f)
            }
        }
    }

    val Store: ImageVector by lazy {
        lucideIcon("LucideStore") {
            strokePath {
                moveTo(2f, 7f)
                lineTo(3.4f, 3f)
                arcToRelative(2f, 2f, 0f, false, true, 1.9f, -1.3f)
                horizontalLineTo(18.7f)
                arcToRelative(2f, 2f, 0f, false, true, 1.9f, 1.3f)
                lineTo(22f, 7f)
                moveTo(2f, 7f)
                verticalLineTo(9f)
                arcToRelative(3f, 3f, 0f, false, false, 6f, 0f)
                verticalLineTo(7f)
                moveTo(8f, 7f)
                verticalLineTo(9f)
                arcToRelative(3f, 3f, 0f, false, false, 6f, 0f)
                verticalLineTo(7f)
                moveTo(14f, 7f)
                verticalLineTo(9f)
                arcToRelative(3f, 3f, 0f, false, false, 6f, 0f)
                verticalLineTo(7f)
                moveTo(2f, 7f)
                horizontalLineTo(22f)
                moveTo(4f, 11.5f)
                verticalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
                horizontalLineTo(18f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, -2f)
                verticalLineTo(11.5f)
            }
        }
    }

    val SlidersHorizontal: ImageVector by lazy {
        lucideIcon("LucideSlidersHorizontal") {
            strokePath {
                moveTo(21f, 4f)
                horizontalLineTo(14f)
                moveTo(10f, 4f)
                horizontalLineTo(3f)
                moveTo(21f, 12f)
                horizontalLineTo(12f)
                moveTo(8f, 12f)
                horizontalLineTo(3f)
                moveTo(21f, 20f)
                horizontalLineTo(16f)
                moveTo(12f, 20f)
                horizontalLineTo(3f)
                moveTo(14f, 2f)
                verticalLineTo(6f)
                moveTo(8f, 10f)
                verticalLineTo(14f)
                moveTo(16f, 18f)
                verticalLineTo(22f)
            }
        }
    }

    val Cloud: ImageVector by lazy {
        lucideIcon("LucideCloud") {
            strokePath {
                moveTo(17.5f, 19f)
                horizontalLineTo(9f)
                arcToRelative(7f, 7f, 0f, true, true, 6.71f, -9f)
                horizontalLineToRelative(1.79f)
                arcToRelative(4.5f, 4.5f, 0f, true, true, 0f, 9f)
                close()
            }
        }
    }

    val CloudUpload: ImageVector by lazy {
        lucideIcon("LucideCloudUpload") {
            strokePath {
                moveTo(4f, 14.9f)
                arcToRelative(7f, 7f, 0f, true, true, 12.71f, -4.9f)
                horizontalLineToRelative(1.79f)
                arcToRelative(4.5f, 4.5f, 0f, false, true, 2.5f, 8.24f)
                moveTo(12f, 13f)
                verticalLineTo(21f)
                moveTo(8.5f, 16.5f)
                lineTo(12f, 13f)
                lineTo(15.5f, 16.5f)
            }
        }
    }

    val CloudCheck: ImageVector by lazy {
        lucideIcon("LucideCloudCheck") {
            strokePath {
                moveTo(18f, 10f)
                horizontalLineToRelative(-1.26f)
                arcTo(8f, 8f, 0f, true, false, 7f, 16.25f)
                moveTo(10f, 18f)
                lineTo(13f, 21f)
                lineTo(20f, 14f)
            }
        }
    }

    val RotateCcw: ImageVector by lazy {
        lucideIcon("LucideRotateCcw") {
            strokePath {
                moveTo(3f, 12f)
                arcToRelative(9f, 9f, 0f, true, false, 9f, -9f)
                arcToRelative(9.75f, 9.75f, 0f, false, false, -6.74f, 2.74f)
                lineTo(3f, 8f)
                moveTo(3f, 3f)
                verticalLineTo(8f)
                horizontalLineTo(8f)
            }
        }
    }

    val Share2: ImageVector by lazy {
        lucideIcon("LucideShare2") {
            strokePath {
                moveTo(21f, 5f)
                arcToRelative(3f, 3f, 0f, true, true, -6f, 0f)
                arcToRelative(3f, 3f, 0f, true, true, 6f, 0f)
                close()
                moveTo(9f, 12f)
                arcToRelative(3f, 3f, 0f, true, true, -6f, 0f)
                arcToRelative(3f, 3f, 0f, true, true, 6f, 0f)
                close()
                moveTo(21f, 19f)
                arcToRelative(3f, 3f, 0f, true, true, -6f, 0f)
                arcToRelative(3f, 3f, 0f, true, true, 6f, 0f)
                close()
                moveTo(8.59f, 13.51f)
                lineTo(15.42f, 17.49f)
                moveTo(15.41f, 6.51f)
                lineTo(8.59f, 10.49f)
            }
        }
    }

    val MoreVertical: ImageVector by lazy {
        lucideIcon("LucideMoreVertical") {
            strokePath {
                moveTo(13f, 5f)
                arcToRelative(1f, 1f, 0f, true, true, -2f, 0f)
                arcToRelative(1f, 1f, 0f, true, true, 2f, 0f)
                close()
                moveTo(13f, 12f)
                arcToRelative(1f, 1f, 0f, true, true, -2f, 0f)
                arcToRelative(1f, 1f, 0f, true, true, 2f, 0f)
                close()
                moveTo(13f, 19f)
                arcToRelative(1f, 1f, 0f, true, true, -2f, 0f)
                arcToRelative(1f, 1f, 0f, true, true, 2f, 0f)
                close()
            }
        }
    }

    val Globe: ImageVector by lazy {
        lucideIcon("LucideGlobe") {
            strokePath {
                moveTo(22f, 12f)
                arcToRelative(10f, 10f, 0f, true, true, -20f, 0f)
                arcToRelative(10f, 10f, 0f, true, true, 20f, 0f)
                close()
                moveTo(2f, 12f)
                horizontalLineTo(22f)
                moveTo(12f, 2f)
                arcToRelative(15.3f, 15.3f, 0f, false, true, 4f, 10f)
                arcToRelative(15.3f, 15.3f, 0f, false, true, -4f, 10f)
                arcToRelative(15.3f, 15.3f, 0f, false, true, -4f, -10f)
                arcToRelative(15.3f, 15.3f, 0f, false, true, 4f, -10f)
                close()
            }
        }
    }

    val Calendar: ImageVector by lazy {
        lucideIcon("LucideCalendar") {
            strokePath {
                moveTo(5f, 4f)
                horizontalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(6f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                close()
                moveTo(16f, 2f)
                verticalLineTo(6f)
                moveTo(8f, 2f)
                verticalLineTo(6f)
                moveTo(3f, 10f)
                horizontalLineTo(21f)
            }
        }
    }

    val Info: ImageVector by lazy {
        lucideIcon("LucideInfo") {
            strokePath {
                moveTo(22f, 12f)
                arcToRelative(10f, 10f, 0f, true, true, -20f, 0f)
                arcToRelative(10f, 10f, 0f, true, true, 20f, 0f)
                close()
                moveTo(12f, 16f)
                verticalLineTo(12f)
                moveTo(12f, 8f)
                horizontalLineTo(12.01f)
            }
        }
    }

    val LogOut: ImageVector by lazy {
        lucideIcon("LucideLogOut", autoMirror = true) {
            strokePath {
                moveTo(9f, 21f)
                horizontalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineTo(9f)
                moveTo(16f, 17f)
                lineTo(21f, 12f)
                lineTo(16f, 7f)
                moveTo(21f, 12f)
                horizontalLineTo(9f)
            }
        }
    }

    val Copy: ImageVector by lazy {
        lucideIcon("LucideCopy") {
            strokePath {
                moveTo(10f, 8f)
                horizontalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(10f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(10f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                close()
                moveTo(4f, 16f)
                curveTo(2.9f, 16f, 2f, 15.1f, 2f, 14f)
                verticalLineTo(4f)
                curveTo(2f, 2.9f, 2.9f, 2f, 4f, 2f)
                horizontalLineTo(14f)
                curveTo(15.1f, 2f, 16f, 2.9f, 16f, 4f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        lucideIcon("LucideClock") {
            strokePath {
                moveTo(22f, 12f)
                arcToRelative(10f, 10f, 0f, true, true, -20f, 0f)
                arcToRelative(10f, 10f, 0f, true, true, 20f, 0f)
                close()
                moveTo(12f, 6f)
                verticalLineTo(12f)
                lineTo(16f, 14f)
            }
        }
    }

    val History: ImageVector by lazy {
        lucideIcon("LucideHistory") {
            strokePath {
                moveTo(3f, 12f)
                arcToRelative(9f, 9f, 0f, true, false, 9f, -9f)
                arcToRelative(9.75f, 9.75f, 0f, false, false, -6.74f, 2.74f)
                lineTo(3f, 8f)
                moveTo(3f, 3f)
                verticalLineTo(8f)
                horizontalLineTo(8f)
                moveTo(12f, 7f)
                verticalLineTo(12f)
                lineTo(16f, 14f)
            }
        }
    }

    val Smartphone: ImageVector by lazy {
        lucideIcon("LucideSmartphone") {
            strokePath {
                moveTo(7f, 2f)
                horizontalLineTo(17f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(7f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(4f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                close()
                moveTo(12f, 18f)
                horizontalLineTo(12.01f)
            }
        }
    }

    val Tag: ImageVector by lazy {
        lucideIcon("LucideTag") {
            strokePath {
                moveTo(12.586f, 2.586f)
                arcTo(2f, 2f, 0f, false, false, 11.172f, 2f)
                horizontalLineTo(4f)
                arcToRelative(2f, 2f, 0f, false, false, -2f, 2f)
                verticalLineToRelative(7.172f)
                arcToRelative(2f, 2f, 0f, false, false, 0.586f, 1.414f)
                lineToRelative(8.704f, 8.704f)
                arcToRelative(2.426f, 2.426f, 0f, false, false, 3.42f, 0f)
                lineToRelative(6.58f, -6.58f)
                arcToRelative(2.426f, 2.426f, 0f, false, false, 0f, -3.42f)
                close()
                moveTo(7.5f, 7f)
                arcToRelative(0.5f, 0.5f, 0f, true, true, -1f, 0f)
                arcToRelative(0.5f, 0.5f, 0f, true, true, 1f, 0f)
                close()
            }
        }
    }

    val ExternalLink: ImageVector by lazy {
        lucideIcon("LucideExternalLink") {
            strokePath {
                moveTo(15f, 3f)
                horizontalLineTo(21f)
                verticalLineTo(9f)
                moveTo(10f, 14f)
                lineTo(21f, 3f)
                moveTo(18f, 13f)
                verticalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(8f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineTo(11f)
            }
        }
    }

    val Zap: ImageVector by lazy {
        lucideIcon("LucideZap") {
            strokePath {
                moveTo(4f, 14f)
                arcToRelative(1f, 1f, 0f, false, true, -0.78f, -1.63f)
                lineToRelative(9.9f, -10.2f)
                arcToRelative(0.5f, 0.5f, 0f, false, true, 0.86f, 0.46f)
                lineToRelative(-1.92f, 6.02f)
                arcTo(1f, 1f, 0f, false, false, 13f, 10f)
                horizontalLineToRelative(7f)
                arcToRelative(1f, 1f, 0f, false, true, 0.78f, 1.63f)
                lineToRelative(-9.9f, 10.2f)
                arcToRelative(0.5f, 0.5f, 0f, false, true, -0.86f, -0.46f)
                lineToRelative(1.92f, -6.02f)
                arcTo(1f, 1f, 0f, false, false, 11f, 14f)
                close()
            }
        }
    }

    val Download: ImageVector by lazy {
        lucideIcon("LucideDownload") {
            strokePath {
                moveTo(21f, 15f)
                verticalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(15f)
                moveTo(7f, 10f)
                lineTo(12f, 15f)
                lineTo(17f, 10f)
                moveTo(12f, 15f)
                verticalLineTo(3f)
            }
        }
    }

    val FolderOpen: ImageVector by lazy {
        lucideIcon("LucideFolderOpen") {
            strokePath {
                moveTo(6f, 14f)
                lineToRelative(1.5f, -2.9f)
                arcTo(2f, 2f, 0f, false, true, 9.24f, 10f)
                horizontalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, true, 1.94f, 2.5f)
                lineToRelative(-1.54f, 6f)
                arcToRelative(2f, 2f, 0f, false, true, -1.94f, 1.5f)
                horizontalLineTo(4f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineToRelative(3.9f)
                arcToRelative(2f, 2f, 0f, false, true, 1.69f, 0.9f)
                lineToRelative(0.81f, 1.2f)
                arcToRelative(2f, 2f, 0f, false, false, 1.67f, 0.9f)
                horizontalLineTo(18f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(10f)
            }
        }
    }

    val UserCheck: ImageVector by lazy {
        lucideIcon("LucideUserCheck") {
            strokePath {
                moveTo(16f, 21f)
                verticalLineToRelative(-2f)
                arcToRelative(4f, 4f, 0f, false, false, -4f, -4f)
                horizontalLineTo(6f)
                arcToRelative(4f, 4f, 0f, false, false, -4f, 4f)
                verticalLineToRelative(2f)
                moveTo(13f, 7f)
                arcToRelative(4f, 4f, 0f, true, true, -8f, 0f)
                arcToRelative(4f, 4f, 0f, true, true, 8f, 0f)
                close()
                moveTo(16f, 11f)
                lineTo(18f, 13f)
                lineTo(22f, 9f)
            }
        }
    }

    val Mail: ImageVector by lazy {
        lucideIcon("LucideMail") {
            strokePath {
                moveTo(4f, 4f)
                horizontalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(18f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(4f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(6f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                close()
                moveTo(22f, 7f)
                lineTo(13.03f, 12.7f)
                arcToRelative(1.94f, 1.94f, 0f, false, true, -2.06f, 0f)
                lineTo(2f, 7f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        lucideIcon("LucideChevronDown") {
            strokePath {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        lucideIcon("LucideChevronUp") {
            strokePath {
                moveTo(18f, 15f)
                lineTo(12f, 9f)
                lineTo(6f, 15f)
            }
        }
    }

    val Sparkles: ImageVector by lazy {
        lucideIcon("LucideSparkles") {
            strokePath {
                moveTo(9.937f, 15.5f)
                arcTo(2f, 2f, 0f, false, false, 8.5f, 14.063f)
                lineToRelative(-6.135f, -1.582f)
                arcToRelative(0.5f, 0.5f, 0f, false, true, 0f, -0.962f)
                lineTo(8.5f, 9.936f)
                arcTo(2f, 2f, 0f, false, false, 9.937f, 8.5f)
                lineToRelative(1.582f, -6.135f)
                arcToRelative(0.5f, 0.5f, 0f, false, true, 0.963f, 0f)
                lineTo(14.063f, 8.5f)
                arcTo(2f, 2f, 0f, false, false, 15.5f, 9.937f)
                lineToRelative(6.135f, 1.581f)
                arcToRelative(0.5f, 0.5f, 0f, false, true, 0f, 0.964f)
                lineTo(15.5f, 14.063f)
                arcToRelative(2f, 2f, 0f, false, false, -1.437f, 1.437f)
                lineToRelative(-1.582f, 6.135f)
                arcToRelative(0.5f, 0.5f, 0f, false, true, -0.963f, 0f)
                close()
                moveTo(20f, 3f)
                verticalLineTo(7f)
                moveTo(22f, 5f)
                horizontalLineTo(18f)
            }
        }
    }

    val Mic: ImageVector by lazy {
        lucideIcon("LucideMic") {
            strokePath {
                moveTo(12f, 2f)
                arcToRelative(3f, 3f, 0f, false, false, -3f, 3f)
                verticalLineToRelative(7f)
                arcToRelative(3f, 3f, 0f, false, false, 6f, 0f)
                verticalLineTo(5f)
                arcToRelative(3f, 3f, 0f, false, false, -3f, -3f)
                close()
                moveTo(19f, 10f)
                verticalLineToRelative(2f)
                arcToRelative(7f, 7f, 0f, false, true, -14f, 0f)
                verticalLineToRelative(-2f)
                moveTo(12f, 19f)
                verticalLineToRelative(3f)
                moveTo(8f, 22f)
                horizontalLineTo(16f)
            }
        }
    }

    val SquareStop: ImageVector by lazy {
        lucideIcon("LucideSquareStop") {
            strokePath {
                moveTo(5f, 5f)
                horizontalLineTo(19f)
                verticalLineTo(19f)
                horizontalLineTo(5f)
                close()
            }
        }
    }

    val ArrowLeft: ImageVector by lazy {
        lucideIcon("LucideArrowLeft", autoMirror = true) {
            strokePath {
                moveTo(12f, 19f)
                lineTo(5f, 12f)
                lineTo(12f, 5f)
                moveTo(19f, 12f)
                horizontalLineTo(5f)
            }
        }
    }

    val Package: ImageVector by lazy {
        lucideIcon("LucidePackage") {
            strokePath {
                moveTo(11f, 21.73f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, 0f)
                lineToRelative(7f, -4f)
                arcTo(2f, 2f, 0f, false, false, 21f, 16f)
                verticalLineTo(8f)
                arcToRelative(2f, 2f, 0f, false, false, -1f, -1.73f)
                lineToRelative(-7f, -4f)
                arcToRelative(2f, 2f, 0f, false, false, -2f, 0f)
                lineToRelative(-7f, 4f)
                arcTo(2f, 2f, 0f, false, false, 3f, 8f)
                verticalLineToRelative(8f)
                arcToRelative(2f, 2f, 0f, false, false, 1f, 1.73f)
                close()
                moveTo(12f, 22f)
                verticalLineTo(12f)
                moveTo(3.29f, 7f)
                lineTo(12f, 12f)
                lineToRelative(8.71f, -5f)
                moveTo(7.5f, 4.27f)
                lineToRelative(9f, 5.15f)
            }
        }
    }

    val ShoppingCart: ImageVector by lazy {
        lucideIcon("LucideShoppingCart") {
            strokePath {
                moveTo(8f, 21f)
                arcToRelative(1f, 1f, 0f, true, true, -2f, 0f)
                arcToRelative(1f, 1f, 0f, true, true, 2f, 0f)
                close()
                moveTo(19f, 21f)
                arcToRelative(1f, 1f, 0f, true, true, -2f, 0f)
                arcToRelative(1f, 1f, 0f, true, true, 2f, 0f)
                close()
                moveTo(2.05f, 2.05f)
                horizontalLineToRelative(2f)
                lineToRelative(2.66f, 12.42f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, 1.58f)
                horizontalLineToRelative(9.78f)
                arcToRelative(2f, 2f, 0f, false, false, 1.95f, -1.57f)
                lineToRelative(1.65f, -7.43f)
                horizontalLineTo(5.12f)
            }
        }
    }

    val Users: ImageVector by lazy {
        lucideIcon("LucideUsers") {
            strokePath {
                moveTo(16f, 21f)
                verticalLineToRelative(-2f)
                arcToRelative(4f, 4f, 0f, false, false, -4f, -4f)
                horizontalLineTo(6f)
                arcToRelative(4f, 4f, 0f, false, false, -4f, 4f)
                verticalLineToRelative(2f)
                moveTo(13f, 7f)
                arcToRelative(4f, 4f, 0f, true, true, -8f, 0f)
                arcToRelative(4f, 4f, 0f, true, true, 8f, 0f)
                close()
                moveTo(22f, 21f)
                verticalLineToRelative(-2f)
                arcToRelative(4f, 4f, 0f, false, false, -3f, -3.87f)
                moveTo(16f, 3.13f)
                arcToRelative(4f, 4f, 0f, false, true, 0f, 7.75f)
            }
        }
    }

    val UserPlus: ImageVector by lazy {
        lucideIcon("LucideUserPlus") {
            strokePath {
                moveTo(16f, 21f)
                verticalLineToRelative(-2f)
                arcToRelative(4f, 4f, 0f, false, false, -4f, -4f)
                horizontalLineTo(6f)
                arcToRelative(4f, 4f, 0f, false, false, -4f, 4f)
                verticalLineToRelative(2f)
                moveTo(13f, 7f)
                arcToRelative(4f, 4f, 0f, true, true, -8f, 0f)
                arcToRelative(4f, 4f, 0f, true, true, 8f, 0f)
                close()
                moveTo(19f, 8f)
                verticalLineToRelative(6f)
                moveTo(22f, 11f)
                horizontalLineToRelative(-6f)
            }
        }
    }

    val RefreshCw: ImageVector by lazy {
        lucideIcon("LucideRefreshCw") {
            strokePath {
                moveTo(3f, 12f)
                arcToRelative(9f, 9f, 0f, false, true, 9f, -9f)
                arcToRelative(9.75f, 9.75f, 0f, false, true, 6.74f, 2.74f)
                lineTo(21f, 8f)
                moveTo(21f, 3f)
                verticalLineToRelative(5f)
                horizontalLineToRelative(-5f)
                moveTo(21f, 12f)
                arcToRelative(9f, 9f, 0f, false, true, -9f, 9f)
                arcToRelative(9.75f, 9.75f, 0f, false, true, -6.74f, -2.74f)
                lineTo(3f, 16f)
                moveTo(8f, 16f)
                horizontalLineTo(3f)
                verticalLineToRelative(5f)
            }
        }
    }

    val Leaf: ImageVector by lazy {
        lucideIcon("LucideLeaf") {
            strokePath {
                moveTo(11f, 20f)
                arcTo(7f, 7f, 0f, false, true, 9.8f, 6.1f)
                curveTo(15.5f, 5f, 17f, 4.48f, 19f, 2f)
                curveTo(20f, 4f, 21.18f, 6.18f, 20f, 10f)
                curveTo(19f, 13.5f, 15.5f, 19f, 11f, 20f)
                close()
                moveTo(2f, 21f)
                curveTo(2f, 18f, 3.85f, 15.64f, 7.08f, 15f)
                curveTo(9.5f, 14.52f, 12f, 13f, 13f, 12f)
            }
        }
    }

    val SprayCan: ImageVector by lazy {
        lucideIcon("LucideSprayCan") {
            strokePath {
                moveTo(3f, 3f)
                horizontalLineTo(3.01f)
                moveTo(7f, 5f)
                horizontalLineTo(7.01f)
                moveTo(11f, 7f)
                horizontalLineTo(11.01f)
                moveTo(3f, 7f)
                horizontalLineTo(3.01f)
                moveTo(7f, 9f)
                horizontalLineTo(7.01f)
                moveTo(3f, 11f)
                horizontalLineTo(3.01f)
                moveTo(15f, 5f)
                horizontalLineTo(19f)
                verticalLineTo(9f)
                horizontalLineTo(15f)
                close()
                moveTo(19f, 9f)
                lineTo(21f, 11f)
                verticalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(15f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(11f)
                close()
                moveTo(13f, 14f)
                horizontalLineTo(21f)
                moveTo(13f, 18f)
                horizontalLineTo(21f)
            }
        }
    }

    val Camera: ImageVector by lazy {
        lucideIcon("LucideCamera") {
            strokePath {
                moveTo(14.5f, 4f)
                horizontalLineTo(9.5f)
                lineTo(7f, 7f)
                horizontalLineTo(4f)
                arcToRelative(2f, 2f, 0f, false, false, -2f, 2f)
                verticalLineTo(18f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
                horizontalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, -2f)
                verticalLineTo(9f)
                arcToRelative(2f, 2f, 0f, false, false, -2f, -2f)
                horizontalLineTo(17f)
                close()
                moveTo(15f, 13f)
                arcToRelative(3f, 3f, 0f, true, true, -6f, 0f)
                arcToRelative(3f, 3f, 0f, true, true, 6f, 0f)
                close()
            }
        }
    }

    // v54.19 receipt scan entry + PDF export
    val Receipt: ImageVector by lazy {
        lucideIcon("LucideReceipt") {
            strokePath {
                moveTo(4f, 2f)
                verticalLineTo(20f)
                lineTo(6f, 19f)
                lineTo(8f, 20f)
                lineTo(10f, 19f)
                lineTo(12f, 20f)
                lineTo(14f, 19f)
                lineTo(16f, 20f)
                lineTo(18f, 19f)
                lineTo(20f, 20f)
                verticalLineTo(2f)
                lineTo(18f, 3f)
                lineTo(16f, 2f)
                lineTo(14f, 3f)
                lineTo(12f, 2f)
                lineTo(10f, 3f)
                lineTo(8f, 2f)
                lineTo(6f, 3f)
                close()
                moveTo(8f, 7f)
                horizontalLineTo(16f)
                moveTo(8f, 11f)
                horizontalLineTo(16f)
                moveTo(8f, 15f)
                horizontalLineTo(13f)
            }
        }
    }

    val FileText: ImageVector by lazy {
        lucideIcon("LucideFileText") {
            strokePath {
                moveTo(14f, 2f)
                horizontalLineTo(6f)
                verticalLineTo(20f)
                horizontalLineTo(18f)
                verticalLineTo(8f)
                close()
                moveTo(14f, 2f)
                verticalLineTo(8f)
                horizontalLineTo(18f)
                moveTo(16f, 13f)
                horizontalLineTo(8f)
                moveTo(16f, 17f)
                horizontalLineTo(8f)
                moveTo(10f, 9f)
                horizontalLineTo(8f)
            }
        }
    }

    val ImageUp: ImageVector by lazy {
        lucideIcon("LucideImageUp") {
            strokePath {
                moveTo(10.3f, 21f)
                horizontalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineToRelative(14f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineToRelative(10f)
                lineToRelative(-3.1f, -3.1f)
                arcToRelative(2f, 2f, 0f, false, false, -2.814f, 0.014f)
                lineTo(6f, 21f)
                moveTo(11f, 9f)
                arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
                arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
                close()
                moveTo(14f, 19.5f)
                lineToRelative(3f, -3f)
                lineToRelative(3f, 3f)
                moveTo(17f, 22f)
                verticalLineToRelative(-5.5f)
            }
        }
    }

    val Bookmark: ImageVector by lazy {
        lucideIcon("LucideBookmark") {
            strokePath {
                moveTo(19f, 21f)
                lineToRelative(-7f, -4f)
                lineToRelative(-7f, 4f)
                verticalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineToRelative(10f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                close()
            }
        }
    }

    val Apple: ImageVector by lazy {
        lucideIcon("LucideApple") {
            strokePath {
                moveTo(12f, 20.94f)
                curveTo(10.5f, 20.94f, 9.2f, 20.4f, 8.2f, 19.7f)
                curveTo(5.7f, 17.9f, 4f, 14.3f, 4f, 10.5f)
                curveTo(4f, 7.5f, 6.2f, 5.5f, 8.8f, 5.5f)
                curveTo(10.1f, 5.5f, 11.2f, 6f, 12f, 6.6f)
                curveTo(12.8f, 6f, 13.9f, 5.5f, 15.2f, 5.5f)
                curveTo(17.8f, 5.5f, 20f, 7.5f, 20f, 10.5f)
                curveTo(20f, 14.3f, 18.3f, 17.9f, 15.8f, 19.7f)
                curveTo(14.8f, 20.4f, 13.5f, 20.94f, 12f, 20.94f)
                close()
                moveTo(12f, 6.5f)
                curveTo(12f, 4.5f, 13.5f, 2.5f, 15.5f, 2f)
            }
        }
    }

    val Fish: ImageVector by lazy {
        lucideIcon("LucideFish") {
            strokePath {
                moveTo(6.5f, 12f)
                curveTo(6.5f, 7.5f, 11.5f, 5.5f, 16f, 7.5f)
                curveTo(18.5f, 8.6f, 20.5f, 10.5f, 21.5f, 12f)
                curveTo(20.5f, 13.5f, 18.5f, 15.4f, 16f, 16.5f)
                curveTo(11.5f, 18.5f, 6.5f, 16.5f, 6.5f, 12f)
                close()
                moveTo(6.5f, 12f)
                lineTo(2.5f, 8.5f)
                lineTo(3.5f, 12f)
                lineTo(2.5f, 15.5f)
                close()
                moveTo(17f, 11f)
                horizontalLineTo(17.01f)
            }
        }
    }

    val Coffee: ImageVector by lazy {
        lucideIcon("LucideCoffee") {
            strokePath {
                moveTo(17f, 8f)
                horizontalLineTo(18f)
                arcToRelative(4f, 4f, 0f, true, true, 0f, 8f)
                horizontalLineTo(17f)
                moveTo(3f, 8f)
                horizontalLineTo(17f)
                verticalLineTo(17f)
                arcToRelative(4f, 4f, 0f, false, true, -4f, 4f)
                horizontalLineTo(7f)
                arcToRelative(4f, 4f, 0f, false, true, -4f, -4f)
                close()
                moveTo(6f, 2f)
                verticalLineTo(4f)
                moveTo(10f, 2f)
                verticalLineTo(4f)
                moveTo(14f, 2f)
                verticalLineTo(4f)
            }
        }
    }

    val Cookie: ImageVector by lazy {
        lucideIcon("LucideCookie") {
            strokePath {
                moveTo(12f, 2f)
                arcToRelative(10f, 10f, 0f, true, false, 10f, 10f)
                arcToRelative(4f, 4f, 0f, false, true, -5f, -5f)
                arcToRelative(4f, 4f, 0f, false, true, -5f, -5f)
                close()
                moveTo(8.5f, 8.5f)
                horizontalLineTo(8.51f)
                moveTo(16f, 15.5f)
                horizontalLineTo(16.01f)
                moveTo(12f, 12f)
                horizontalLineTo(12.01f)
                moveTo(11f, 17f)
                horizontalLineTo(11.01f)
                moveTo(7f, 14f)
                horizontalLineTo(7.01f)
            }
        }
    }

    val Utensils: ImageVector by lazy {
        lucideIcon("LucideUtensils") {
            strokePath {
                moveTo(3f, 2f)
                verticalLineTo(9f)
                curveTo(3f, 10.1f, 3.9f, 11f, 5f, 11f)
                horizontalLineTo(7f)
                curveTo(8.1f, 11f, 9f, 10.1f, 9f, 9f)
                verticalLineTo(2f)
                moveTo(6f, 2f)
                verticalLineTo(22f)
                moveTo(19f, 2f)
                verticalLineTo(15f)
                horizontalLineTo(15f)
                curveTo(15f, 9f, 16.5f, 4f, 19f, 2f)
                close()
                moveTo(19f, 15f)
                verticalLineTo(22f)
            }
        }
    }

    val Snowflake: ImageVector by lazy {
        lucideIcon("LucideSnowflake") {
            strokePath {
                moveTo(12f, 2f)
                verticalLineTo(22f)
                moveTo(3.34f, 7f)
                lineTo(20.66f, 17f)
                moveTo(20.66f, 7f)
                lineTo(3.34f, 17f)
                moveTo(9f, 4f)
                lineTo(12f, 6.5f)
                lineTo(15f, 4f)
                moveTo(9f, 20f)
                lineTo(12f, 17.5f)
                lineTo(15f, 20f)
                moveTo(4f, 11f)
                lineTo(6.5f, 9f)
                lineTo(5f, 6f)
                moveTo(20f, 11f)
                lineTo(17.5f, 9f)
                lineTo(19f, 6f)
                moveTo(4f, 13f)
                lineTo(6.5f, 15f)
                lineTo(5f, 18f)
                moveTo(20f, 13f)
                lineTo(17.5f, 15f)
                lineTo(19f, 18f)
            }
        }
    }

    val Flame: ImageVector by lazy {
        lucideIcon("LucideFlame") {
            strokePath {
                moveTo(12f, 2f)
                curveTo(16f, 6.5f, 19f, 10f, 19f, 14f)
                arcToRelative(7f, 7f, 0f, true, true, -14f, 0f)
                curveTo(5f, 10f, 8f, 6.5f, 12f, 2f)
                close()
                moveTo(12f, 11f)
                curveTo(13.5f, 12.8f, 14.5f, 14f, 14.5f, 15.5f)
                arcToRelative(2.5f, 2.5f, 0f, true, true, -5f, 0f)
                curveTo(9.5f, 14f, 10.5f, 12.8f, 12f, 11f)
                close()
            }
        }
    }

    val Star: ImageVector by lazy {
        lucideIcon("LucideStar") {
            strokePath {
                moveTo(12f, 2f)
                lineTo(15.09f, 8.26f)
                lineTo(22f, 9.27f)
                lineTo(17f, 14.14f)
                lineTo(18.18f, 21.02f)
                lineTo(12f, 17.77f)
                lineTo(5.82f, 21.02f)
                lineTo(7f, 14.14f)
                lineTo(2f, 9.27f)
                lineTo(8.91f, 8.26f)
                close()
            }
        }
    }

    val Heart: ImageVector by lazy {
        lucideIcon("LucideHeart") {
            strokePath {
                moveTo(19f, 14f)
                curveTo(20.49f, 12.54f, 22f, 10.79f, 22f, 8.5f)
                arcToRelative(5.5f, 5.5f, 0f, false, false, -5.5f, -5.5f)
                curveTo(14.74f, 3f, 13.15f, 3.85f, 12f, 5f)
                curveTo(10.85f, 3.85f, 9.26f, 3f, 7.5f, 3f)
                arcTo(5.5f, 5.5f, 0f, false, false, 2f, 8.5f)
                curveTo(2f, 10.8f, 3.5f, 12.55f, 5f, 14f)
                lineTo(12f, 21f)
                close()
            }
        }
    }

    val Home: ImageVector by lazy {
        lucideIcon("LucideHome") {
            strokePath {
                moveTo(3f, 10f)
                lineTo(12f, 3f)
                lineTo(21f, 10f)
                verticalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                close()
                moveTo(9f, 22f)
                verticalLineTo(12f)
                horizontalLineTo(15f)
                verticalLineTo(22f)
            }
        }
    }

    val PawPrint: ImageVector by lazy {
        lucideIcon("LucidePawPrint") {
            strokePath {
                moveTo(6.5f, 9.5f)
                arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
                arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
                close()
                moveTo(11.5f, 5.5f)
                arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
                arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
                close()
                moveTo(16.5f, 5.5f)
                arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
                arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
                close()
                moveTo(21.5f, 9.5f)
                arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
                arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
                close()
                moveTo(12f, 12f)
                curveTo(9f, 12f, 6.5f, 14.5f, 6.5f, 17.5f)
                curveTo(6.5f, 19.5f, 8.2f, 20.5f, 10f, 20f)
                curveTo(11.2f, 19.6f, 12.8f, 19.6f, 14f, 20f)
                curveTo(15.8f, 20.5f, 17.5f, 19.5f, 17.5f, 17.5f)
                curveTo(17.5f, 14.5f, 15f, 12f, 12f, 12f)
                close()
            }
        }
    }

    val Gift: ImageVector by lazy {
        lucideIcon("LucideGift") {
            strokePath {
                moveTo(3f, 8f)
                horizontalLineTo(21f)
                verticalLineTo(12f)
                horizontalLineTo(3f)
                close()
                moveTo(19f, 12f)
                verticalLineTo(21f)
                horizontalLineTo(5f)
                verticalLineTo(12f)
                moveTo(12f, 8f)
                verticalLineTo(21f)
                moveTo(12f, 8f)
                horizontalLineTo(7.5f)
                arcToRelative(2.5f, 2.5f, 0f, true, true, 0f, -5f)
                curveTo(11f, 3f, 12f, 8f, 12f, 8f)
                close()
                moveTo(12f, 8f)
                horizontalLineTo(16.5f)
                arcToRelative(2.5f, 2.5f, 0f, true, false, 0f, -5f)
                curveTo(13f, 3f, 12f, 8f, 12f, 8f)
                close()
            }
        }
    }

    val Pill: ImageVector by lazy {
        lucideIcon("LucidePill") {
            strokePath {
                moveTo(10.5f, 20.5f)
                lineTo(20.5f, 10.5f)
                arcToRelative(4.95f, 4.95f, 0f, true, false, -7f, -7f)
                lineTo(3.5f, 13.5f)
                arcToRelative(4.95f, 4.95f, 0f, true, false, 7f, 7f)
                close()
                moveTo(8.5f, 8.5f)
                lineTo(15.5f, 15.5f)
            }
        }
    }

    val Shirt: ImageVector by lazy {
        lucideIcon("LucideShirt") {
            strokePath {
                moveTo(20.38f, 3.46f)
                lineTo(16f, 2f)
                arcToRelative(4f, 4f, 0f, false, true, -8f, 0f)
                lineTo(3.62f, 3.46f)
                arcToRelative(2f, 2f, 0f, false, false, -1.34f, 2.23f)
                lineToRelative(0.58f, 3.47f)
                arcToRelative(1f, 1f, 0f, false, false, 0.99f, 0.84f)
                horizontalLineTo(6f)
                verticalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
                horizontalLineTo(16f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, -2f)
                verticalLineTo(10f)
                horizontalLineTo(20.15f)
                arcToRelative(1f, 1f, 0f, false, false, 0.99f, -0.84f)
                lineToRelative(0.58f, -3.47f)
                arcToRelative(2f, 2f, 0f, false, false, -1.34f, -2.23f)
                close()
            }
        }
    }

    val Baby: ImageVector by lazy {
        lucideIcon("LucideBaby") {
            strokePath {
                moveTo(9f, 12f)
                horizontalLineTo(9.01f)
                moveTo(15f, 12f)
                horizontalLineTo(15.01f)
                moveTo(10f, 16f)
                curveTo(10.8f, 16.7f, 13.2f, 16.7f, 14f, 16f)
                moveTo(21f, 12f)
                arcToRelative(9f, 9f, 0f, true, true, -18f, 0f)
                arcToRelative(9f, 9f, 0f, true, true, 18f, 0f)
                close()
                moveTo(12f, 3f)
                curveTo(11f, 5f, 13f, 6.5f, 14f, 5.5f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        lucideIcon("LucideBell") {
            strokePath {
                moveTo(6f, 8f)
                arcToRelative(6f, 6f, 0f, false, true, 12f, 0f)
                curveToRelative(0f, 7f, 3f, 9f, 3f, 9f)
                horizontalLineTo(3f)
                reflectiveCurveToRelative(3f, -2f, 3f, -9f)
                moveTo(10.3f, 21f)
                arcToRelative(1.94f, 1.94f, 0f, false, false, 3.4f, 0f)
            }
        }
    }

    val ScanBarcode: ImageVector by lazy {
        lucideIcon("LucideScanBarcode") {
            strokePath {
                // Four viewfinder corner brackets
                moveTo(3f, 7f)
                verticalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineTo(7f)
                moveTo(17f, 3f)
                horizontalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(7f)
                moveTo(21f, 17f)
                verticalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(17f)
                moveTo(7f, 21f)
                horizontalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(17f)
                // Inner barcode bars
                moveTo(8f, 7f)
                verticalLineTo(17f)
                moveTo(12f, 7f)
                verticalLineTo(17f)
                moveTo(16.5f, 7f)
                verticalLineTo(17f)
            }
        }
    }

    val Flashlight: ImageVector by lazy {
        lucideIcon("LucideFlashlight") {
            strokePath {
                moveTo(18f, 6f)
                curveToRelative(0f, 2f, -2f, 2f, -2f, 4f)
                verticalLineToRelative(10f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineToRelative(-4f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(10f)
                curveToRelative(0f, -2f, -2f, -2f, -2f, -4f)
                verticalLineTo(2f)
                horizontalLineToRelative(12f)
                close()
                moveTo(6f, 6f)
                horizontalLineTo(18f)
                moveTo(12f, 12f)
                horizontalLineTo(12.01f)
            }
        }
    }

    val MapPin: ImageVector by lazy {
        lucideIcon("LucideMapPin") {
            strokePath {
                moveTo(20f, 10f)
                curveTo(20f, 14.993f, 14.461f, 20.193f, 12.601f, 21.799f)
                arcToRelative(1f, 1f, 0f, false, true, -1.202f, 0f)
                curveTo(9.539f, 20.193f, 4f, 14.993f, 4f, 10f)
                arcToRelative(8f, 8f, 0f, false, true, 16f, 0f)
                close()
                moveTo(15f, 10f)
                arcToRelative(3f, 3f, 0f, true, true, -6f, 0f)
                arcToRelative(3f, 3f, 0f, true, true, 6f, 0f)
                close()
            }
        }
    }

    val Navigation: ImageVector by lazy {
        lucideIcon("LucideNavigation") {
            strokePath {
                moveTo(3f, 11f)
                lineTo(22f, 2f)
                lineTo(13f, 21f)
                lineTo(11f, 13f)
                lineTo(3f, 11f)
                close()
            }
        }
    }

    val LocateFixed: ImageVector by lazy {
        lucideIcon("LucideLocateFixed") {
            strokePath {
                moveTo(2f, 12f)
                horizontalLineTo(5f)
                moveTo(19f, 12f)
                horizontalLineTo(22f)
                moveTo(12f, 2f)
                verticalLineTo(5f)
                moveTo(12f, 19f)
                verticalLineTo(22f)
                moveTo(19f, 12f)
                arcToRelative(7f, 7f, 0f, true, true, -14f, 0f)
                arcToRelative(7f, 7f, 0f, true, true, 14f, 0f)
                close()
                moveTo(15f, 12f)
                arcToRelative(3f, 3f, 0f, true, true, -6f, 0f)
                arcToRelative(3f, 3f, 0f, true, true, 6f, 0f)
                close()
            }
        }
    }

    val Phone: ImageVector by lazy {
        lucideIcon("LucidePhone") {
            strokePath {
                moveTo(22f, 16.92f)
                verticalLineToRelative(3f)
                arcToRelative(2f, 2f, 0f, false, true, -2.18f, 2f)
                arcToRelative(19.79f, 19.79f, 0f, false, true, -8.63f, -3.07f)
                arcToRelative(19.5f, 19.5f, 0f, false, true, -6f, -6f)
                arcToRelative(19.79f, 19.79f, 0f, false, true, -3.07f, -8.67f)
                arcTo(2f, 2f, 0f, false, true, 4.11f, 2f)
                horizontalLineToRelative(3f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 1.72f)
                arcToRelative(12.84f, 12.84f, 0f, false, false, 0.7f, 2.81f)
                arcToRelative(2f, 2f, 0f, false, true, -0.45f, 2.11f)
                lineTo(8.09f, 9.91f)
                arcToRelative(16f, 16f, 0f, false, false, 6f, 6f)
                lineToRelative(1.27f, -1.27f)
                arcToRelative(2f, 2f, 0f, false, true, 2.11f, -0.45f)
                arcToRelative(12.84f, 12.84f, 0f, false, false, 2.81f, 0.7f)
                arcTo(2f, 2f, 0f, false, true, 22f, 16.92f)
                close()
            }
        }
    }

    // v54.32 會員卡錢包
    val Wallet: ImageVector by lazy {
        lucideIcon("LucideWallet") {
            strokePath {
                moveTo(21f, 12f)
                verticalLineTo(7f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 5f)
                arcTo(2f, 2f, 0f, false, true, 5f, 3f)
                horizontalLineTo(19f)
                verticalLineTo(7f)
                moveTo(3f, 5f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, false, 5f, 21f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, false, 21f, 19f)
                verticalLineTo(16f)
                horizontalLineTo(18f)
                arcTo(2f, 2f, 0f, false, true, 16f, 14f)
                arcTo(2f, 2f, 0f, false, true, 18f, 12f)
                horizontalLineTo(21f)
                verticalLineTo(16f)
            }
        }
    }

    // v54.29 開支統計（柱圖）
    val ChartColumn: ImageVector by lazy {
        lucideIcon("LucideChartColumn") {
            strokePath {
                moveTo(3f, 3f)
                verticalLineTo(18f)
                arcTo(2f, 2f, 0f, false, false, 5f, 21f)
                horizontalLineTo(21f)
                moveTo(18f, 17f)
                verticalLineTo(9f)
                moveTo(13f, 17f)
                verticalLineTo(5f)
                moveTo(8f, 17f)
                verticalLineTo(13f)
            }
        }
    }
}
