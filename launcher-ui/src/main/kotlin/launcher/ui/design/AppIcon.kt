package launcher.ui.design

import launcher.ui.generated.resources.Res
import launcher.ui.generated.resources.a_bob
import launcher.ui.generated.resources.a_steve
import launcher.ui.generated.resources.aurora_icon
import launcher.ui.generated.resources.b_anvil
import launcher.ui.generated.resources.b_blast
import launcher.ui.generated.resources.b_bookshelf
import launcher.ui.generated.resources.b_dirt
import launcher.ui.generated.resources.b_fabric
import launcher.ui.generated.resources.b_glass
import launcher.ui.generated.resources.b_glowstone
import launcher.ui.generated.resources.b_grass
import launcher.ui.generated.resources.b_planks
import launcher.ui.generated.resources.b_tnt
import launcher.ui.generated.resources.m_fabricapi

/**
 * 设计层图标常量:集中收拢 Compose resources 生成的 snake_case 访问器。
 *
 * 资源文件名按资源库规范只允许小写字母/数字/下划线,与本项目的 camelCase
 * 命名风格不一致;生成的访问器因此只允许出现在本文件,其余代码一律引用
 * 这里的 camelCase 常量。新增图标时同步补一行,不要在业务代码里直接 import
 * launcher.ui.generated.resources。
 */
object AppIcon {
    // 应用
    val aurora = Res.drawable.aurora_icon

    // 头像
    val avatarBob = Res.drawable.a_bob
    val avatarSteve = Res.drawable.a_steve

    // 模组
    val fabricApi = Res.drawable.m_fabricapi

    // 方块纹理(实例/模组行按名称稳定映射)
    val anvil = Res.drawable.b_anvil
    val blast = Res.drawable.b_blast
    val bookshelf = Res.drawable.b_bookshelf
    val dirt = Res.drawable.b_dirt
    val fabric = Res.drawable.b_fabric
    val glass = Res.drawable.b_glass
    val glowstone = Res.drawable.b_glowstone
    val grass = Res.drawable.b_grass
    val planks = Res.drawable.b_planks
    val tnt = Res.drawable.b_tnt
}
