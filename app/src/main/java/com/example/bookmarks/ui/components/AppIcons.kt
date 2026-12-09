package com.example.bookmarks.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 仅补齐 material-icons-core 未包含的少量图标，避免引入 material-icons-extended 全量库。
 * 其余图标一律使用 Icons.Filled.*（core 内置）。
 */
object AppIcons {

    val Folder: ImageVector = vector("Folder") {
        moveTo(10f, 4f)
        lineTo(8f, 2f)
        lineTo(4f, 2f)
        quadTo(2f, 2f, 2f, 4f)
        lineTo(2f, 18f)
        quadTo(2f, 20f, 4f, 20f)
        lineTo(20f, 20f)
        quadTo(22f, 20f, 22f, 18f)
        lineTo(22f, 8f)
        quadTo(22f, 6f, 20f, 6f)
        lineTo(12f, 6f)
        close()
    }

    val Tag: ImageVector = vector("Tag") {
        moveTo(11.17f, 2f)
        lineTo(4f, 2f)
        quadTo(2.9f, 2f, 2f, 2.9f)
        lineTo(2f, 11.17f)
        quadTo(2f, 11.7f, 2.24f, 12.12f)
        lineTo(11.12f, 21f)
        quadTo(11.9f, 21.78f, 13.12f, 21.78f)
        quadTo(14.34f, 21.78f, 15.12f, 21f)
        lineTo(21f, 15.12f)
        quadTo(21.78f, 14.34f, 21.78f, 13.12f)
        quadTo(21.78f, 11.9f, 21f, 11.12f)
        lineTo(12.12f, 2.24f)
        quadTo(11.7f, 2f, 11.17f, 2f)
        close()
        moveTo(6.5f, 8f)
        quadTo(5.67f, 8f, 5f, 7.33f)
        quadTo(5f, 6.5f, 5.67f, 5.67f)
        quadTo(6.5f, 5f, 7.33f, 5f)
        quadTo(8f, 5.67f, 8f, 6.5f)
        quadTo(8f, 7.33f, 7.33f, 8f)
        close()
    }

    val GridView: ImageVector = vector("GridView") {
        moveTo(3f, 3f)
        lineTo(10f, 3f)
        lineTo(10f, 10f)
        lineTo(3f, 10f)
        close()
        moveTo(14f, 3f)
        lineTo(21f, 3f)
        lineTo(21f, 10f)
        lineTo(14f, 10f)
        close()
        moveTo(3f, 14f)
        lineTo(10f, 14f)
        lineTo(10f, 21f)
        lineTo(3f, 21f)
        close()
        moveTo(14f, 14f)
        lineTo(21f, 14f)
        lineTo(21f, 21f)
        lineTo(14f, 21f)
        close()
    }

    private inline fun vector(
        name: String,
        crossinline block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            block()
        }
    }.build()
}
