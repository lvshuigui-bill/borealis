package launcher.ui.design

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image

/**
 * 设计层图标常量:classpath 图标一次性经 Skia 解码为 Painter。
 *
 * 资源文件在 src/main/resources/icons(标准 JVM 资源,Gradle 编译与桌面打包
 * 自动携带),目录即分类(blocks/mods/avatars),文件名与常量统一 camelCase
 * 语义名,代码中不出现 snake_case。新增图标:放好文件后在这里补一行常量。
 */
object AppIcon {
    private fun painter(path: String): Painter = BitmapPainter(
        Image.makeFromEncoded(
            AppIcon::class.java.getResourceAsStream(path)?.readBytes() ?: error("图标资源缺失: $path"),
        ).toComposeImageBitmap(),
    )

    // 应用
    val aurora = painter("/icons/aurora.png")

    // 头像
    val avatarAlex = painter("/icons/avatars/alex.png")
    val avatarSteve = painter("/icons/avatars/steve.png")

    // 模组
    val fabricApi = painter("/icons/mods/fabricapi.png")

    // 方块纹理(实例/模组行按名称稳定映射)
    val anvil = painter("/icons/blocks/anvil.png")
    val blast = painter("/icons/blocks/blast.png")
    val bookshelf = painter("/icons/blocks/bookshelf.png")
    val dirt = painter("/icons/blocks/dirt.png")
    val fabric = painter("/icons/blocks/fabric.png")
    val glass = painter("/icons/blocks/glass.png")
    val glowstone = painter("/icons/blocks/glowstone.png")
    val grass = painter("/icons/blocks/grass.png")
    val planks = painter("/icons/blocks/planks.png")
    val tnt = painter("/icons/blocks/tnt.png")
}
