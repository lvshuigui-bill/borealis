package launcher.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import launcher.ui.generated.resources.Res
import launcher.ui.generated.resources.a_bob
import launcher.ui.generated.resources.a_steve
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
import launcher.ui.model.Account
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// 卡片 / 分隔
// ---------------------------------------------------------------------------

/** 白卡片：极轻投影分层，默认无描边；仅选中态传入 border 时画 1px 状态线。 */
@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    radius: Dp = D.r14,
    border: Color = Color.Transparent,
    elevation: Dp = 2.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val lift = if (onClick != null && hovered) elevation + 2.dp else elevation
    Column(
        modifier
            .then(if (lift > 0.dp) Modifier.shadow(lift, shape, ambientColor = C.shadow, spotColor = C.shadow) else Modifier)
            .clip(shape)
            .background(C.surface)
            .then(if (border != Color.Transparent) Modifier.border(1.dp, border, shape) else Modifier)
            .then(
                if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                else Modifier,
            )
            .padding(padding),
        content = content,
    )
}

@Composable
fun Divider(modifier: Modifier = Modifier, color: Color = C.line) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun VDivider(height: Dp = 16.dp, color: Color = C.line) {
    Box(Modifier.width(1.dp).height(height).background(color))
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().height(22.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = C.tx1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .6.sp, modifier = modifier)
}

// ---------------------------------------------------------------------------
// 按钮
// ---------------------------------------------------------------------------

enum class BtnKind { PRIMARY, SECONDARY, GHOST, DANGER, DANGER_SOFT, PROGRESS }

@Composable
fun Btn(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: BtnKind = BtnKind.SECONDARY,
    height: Dp = 34.dp,
    fontSize: Float = 12.5f,
    icon: ImageVector? = null,
    trailing: ImageVector? = null,
    enabled: Boolean = true,
    progress: Float? = null,
) {
    val shape = RoundedCornerShape(if (height >= 38.dp) D.r10 else D.r9)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg = when (kind) {
        BtnKind.PRIMARY -> if (hovered) C.blue600 else C.blue
        BtnKind.SECONDARY -> if (hovered) C.surface2 else C.surface
        BtnKind.GHOST -> if (hovered) C.surface3 else Color.Transparent
        BtnKind.DANGER -> if (hovered) Color(0xFFA82F2F) else C.err
        BtnKind.DANGER_SOFT -> if (hovered) Color(0xFFFBE1E1) else C.errBg
        BtnKind.PROGRESS -> if (hovered) Color(0xFFE7EEFF) else C.blue50
    }
    val fg = when (kind) {
        BtnKind.PRIMARY, BtnKind.DANGER -> Color.White
        BtnKind.SECONDARY -> C.tx1
        BtnKind.GHOST -> C.tx2
        BtnKind.DANGER_SOFT -> C.err
        BtnKind.PROGRESS -> C.blue700
    }
    Box(
        modifier
            .height(height)
            .then(
                when (kind) {
                    BtnKind.PRIMARY -> Modifier.shadow(4.dp, shape, ambientColor = Color(0x2E2F6BFF), spotColor = Color(0x2E2F6BFF))
                    BtnKind.SECONDARY -> Modifier.shadow(2.dp, shape, ambientColor = C.shadow, spotColor = C.shadow)
                    else -> Modifier
                },
            )
            .clip(shape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = if (height <= 30.dp) 10.dp else 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (kind == BtnKind.PROGRESS) {
            Box(
                Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(C.blue100)
                    .fillMaxWidth((progress ?: 0f).coerceIn(0f, 1f)),
            )
        } else if (progress != null && kind == BtnKind.PRIMARY) {
            Box(
                Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(Color.White.copy(alpha = .18f))
                    .fillMaxWidth(progress.coerceIn(0f, 1f)),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, null, tint = fg.copy(alpha = if (enabled) 1f else .42f), modifier = Modifier.size(if (height <= 30.dp) 13.dp else 14.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text,
                color = fg.copy(alpha = if (enabled) 1f else .42f),
                fontSize = fontSize.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailing != null) {
                Spacer(Modifier.width(5.dp))
                Icon(trailing, null, tint = fg.copy(alpha = .72f), modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
fun IconBtn(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    bordered: Boolean = false,
    tint: Color = C.tx3,
    iconSize: Dp = 15.dp,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(if (bordered) D.r9 else D.r7)
    Box(
        modifier
            .size(size)
            .then(if (bordered) Modifier.shadow(2.dp, shape, ambientColor = C.shadow, spotColor = C.shadow) else Modifier)
            .clip(shape)
            .background(
                when {
                    !enabled -> Color.Transparent
                    hovered -> if (bordered) C.surface2 else C.surface3
                    bordered -> C.surface
                    else -> Color.Transparent
                },
            )
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint.copy(alpha = if (enabled) 1f else .4f), modifier = Modifier.size(iconSize))
    }
}

@Composable
fun TextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = C.blue,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        modifier
            .clip(RoundedCornerShape(D.r7))
            .background(if (hovered) C.blue50 else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = tint, modifier = Modifier.size(12.dp))
        Text(text, color = tint, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------------------
// 标签 / 状态
// ---------------------------------------------------------------------------

enum class Tone { BLUE, OK, WARN, ERR, GRAY, LINE }

@Composable
fun Chip(
    text: String,
    tone: Tone = Tone.GRAY,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    dot: Boolean = false,
    height: Dp = 22.dp,
    fontSize: Float = 11f,
) {
    val (bg, fg) = when (tone) {
        Tone.BLUE -> C.blue50 to C.blue700
        Tone.OK -> C.okBg to C.ok
        Tone.WARN -> C.warnBg to C.warn
        Tone.ERR -> C.errBg to C.err
        Tone.GRAY -> C.surface3 to C.tx2
        Tone.LINE -> C.surface to C.tx2
    }
    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .then(if (tone == Tone.LINE) Modifier.border(1.dp, C.line2, RoundedCornerShape(6.dp)) else Modifier)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (dot) StatusDot(fg, size = 5.dp)
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(11.dp))
        Text(text, color = fg, fontSize = fontSize.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier, size: Dp = 6.dp) {
    Box(modifier.size(size).clip(CircleShape).background(color))
}

// ---------------------------------------------------------------------------
// 输入
// ---------------------------------------------------------------------------

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    height: Dp = 34.dp,
    fontSize: Float = 12.5f,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = C.tx1, fontSize = fontSize.sp),
        cursorBrush = SolidColor(C.blue),
        interactionSource = interaction,
        modifier = modifier
            .height(height)
            .shadow(
                if (focused) 6.dp else 2.dp,
                RoundedCornerShape(D.r9),
                ambientColor = if (focused) C.blue.copy(alpha = .34f) else C.shadow,
                spotColor = if (focused) C.blue.copy(alpha = .34f) else C.shadow,
            )
            .clip(RoundedCornerShape(D.r9))
            .background(C.surface),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(Icons.Outlined.Search, null, tint = C.tx3, modifier = Modifier.size(14.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(placeholder, color = C.tx4, fontSize = fontSize.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    inner()
                }
                trailing?.invoke(this)
            }
        },
    )
}

data class SelectOption(val value: String, val label: String, val enabled: Boolean = true)

@Composable
fun SelectField(
    text: String,
    options: List<SelectOption>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 140.dp,
    height: Dp = 34.dp,
    enabled: Boolean = true,
    fontSize: Float = 12f,
    label: String? = null,
) {
    var open by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(D.r9)
    Box(modifier) {
        Row(
            Modifier
                .width(width)
                .height(height)
                .shadow(if (open) 4.dp else 2.dp, shape, ambientColor = C.shadow, spotColor = C.shadow)
                .clip(shape)
                .background(
                    when {
                        !enabled -> C.surface2
                        open -> C.surface
                        hovered -> C.surface2
                        else -> C.surface
                    },
                )
                .clickable(interactionSource = interaction, indication = null, enabled = enabled) { open = true }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (label != null) {
                Text(label + " ", color = C.tx3, fontSize = fontSize.sp, maxLines = 1)
            }
            Text(
                text,
                color = if (enabled) C.tx1 else C.tx3,
                fontSize = fontSize.sp,
                fontWeight = if (label != null) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Outlined.ExpandMore, null, tint = C.tx3, modifier = Modifier.size(12.dp))
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            offset = DpOffset(0.dp, 4.dp),
            modifier = Modifier.width(width).heightIn(max = 320.dp),
            shape = RoundedCornerShape(D.r11),
            containerColor = C.surface,
            tonalElevation = 0.dp,
            shadowElevation = 18.dp,
        ) {
            options.forEach { o ->
                MenuItem(o.label, { open = false; onSelect(o.value) }, selected = o.label == text, enabled = o.enabled)
            }
        }
    }
}

@Composable
fun ToggleSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier
            .width(30.dp)
            .height(17.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (checked) C.blue else C.line3)
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
    ) {
        Box(
            Modifier
                .padding(start = if (checked) 15.dp else 2.dp, top = 2.dp)
                .size(13.dp)
                .clip(CircleShape)
                .background(Color.White)
                .shadow(1.dp, CircleShape),
        )
    }
}

@Composable
fun CheckBox(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(15.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (checked) C.blue else C.surface3)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(9.dp))
    }
}

data class SegOption(val value: String, val label: String, val icon: ImageVector? = null)

@Composable
fun Segmented(options: List<SegOption>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier, height: Dp = 30.dp) {
    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(D.r9))
            .background(C.surface3)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { o ->
            val on = o.value == selected
            Row(
                Modifier
                    .fillMaxHeight()
                    .then(if (on) Modifier.shadow(2.dp, RoundedCornerShape(D.r7), ambientColor = C.shadow, spotColor = C.shadow) else Modifier)
                    .clip(RoundedCornerShape(D.r7))
                    .background(if (on) C.surface else Color.Transparent)
                    .clickable { onSelect(o.value) }
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (o.icon != null) Icon(o.icon, null, tint = if (on) C.blue else C.tx3, modifier = Modifier.size(13.dp))
                Text(
                    o.label,
                    color = if (on) C.tx1 else C.tx3,
                    fontSize = 11.5.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier, height: Dp = 4.dp, color: Color = C.blue) {
    Box(modifier.height(height).clip(RoundedCornerShape(height / 2)).background(C.surface3)) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(height / 2))
                .background(color),
        )
    }
}

/** 原型里的 6px 轨道 + 白心蓝边滑块；steps 为区间内的档位。 */
@Composable
fun SimpleSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var trackWidth by remember { mutableStateOf(1f) }
    fun snap(x: Float): Float {
        val f = ((x - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
        val stepCount = (steps - 1).coerceAtLeast(1)
        val snapped = (f * stepCount).roundToInt() / stepCount.toFloat()
        return range.start + snapped * (range.endInclusive - range.start)
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(20.dp)
            .pointerInput(range, steps) {
                detectTapGestures { offset -> onValueChange(snap(offset.x)) }
            }
            .pointerInput(range, steps) {
                detectDragGestures { change, _ ->
                    change.consume()
                    onValueChange(snap(change.position.x))
                }
            },
    ) {
        trackWidth = size.width
        val cy = size.height / 2
        val radius = 3.dp.toPx()
        drawRoundRect(C.surface3, topLeft = Offset(0f, cy - radius), size = Size(size.width, radius * 2), cornerRadius = CornerRadius(radius))
        val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
        val x = size.width * fraction
        drawRoundRect(C.blue, topLeft = Offset(0f, cy - radius), size = Size(x, radius * 2), cornerRadius = CornerRadius(radius))
        drawCircle(Color.White, 8.dp.toPx(), Offset(x, cy))
        drawCircle(C.blue, 8.dp.toPx(), Offset(x, cy), style = Stroke(2.dp.toPx()))
    }
}

// ---------------------------------------------------------------------------
// 菜单
// ---------------------------------------------------------------------------

@Composable
fun MenuSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .shadow(18.dp, RoundedCornerShape(D.r12), ambientColor = C.shadowPop, spotColor = C.shadowPop)
            .clip(RoundedCornerShape(D.r12))
            .background(C.surface)
            .padding(5.dp),
        content = content,
    )
}

@Composable
fun MenuItem(
    label: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    danger: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean = true,
    shortcut: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(D.r7))
            .background(if (hovered || selected) C.blue50 else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = if (danger) C.err else C.tx3, modifier = Modifier.size(13.dp))
        Text(
            label,
            color = when {
                !enabled -> C.tx4
                danger -> C.err
                selected -> C.blue700
                else -> C.tx2
            },
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (shortcut != null) Text(shortcut, color = C.tx4, fontSize = 10.sp)
    }
}

@Composable
fun MenuDivider() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp).height(1.dp).background(C.line))
}

@Composable
fun PopupMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    alignment: Alignment = Alignment.TopEnd,
    offset: IntOffset = IntOffset(0, 36),
    width: Dp = 190.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    Popup(
        alignment = alignment,
        offset = offset,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        MenuSurface(Modifier.width(width), content)
    }
}

// ---------------------------------------------------------------------------
// 图标 / 头像 / 图片
// ---------------------------------------------------------------------------

private val blockIcons = mapOf(
    "grass" to Res.drawable.b_grass,
    "planks" to Res.drawable.b_planks,
    "glowstone" to Res.drawable.b_glowstone,
    "bookshelf" to Res.drawable.b_bookshelf,
    "tnt" to Res.drawable.b_tnt,
    "dirt" to Res.drawable.b_dirt,
    "fabric" to Res.drawable.b_fabric,
    "anvil" to Res.drawable.b_anvil,
    "blast" to Res.drawable.b_blast,
    "glass" to Res.drawable.b_glass,
)

@Composable
fun BlockIcon(key: String, size: Dp, modifier: Modifier = Modifier, radius: Dp = 10.dp) {
    Image(
        painter = painterResource(blockIcons.getOrElse(key) { Res.drawable.b_grass }),
        contentDescription = null,
        modifier = modifier.size(size).clip(RoundedCornerShape(radius)),
        contentScale = ContentScale.Fit,
    )
}

/** 模组行图标：Fabric API 使用专门图标，其余按名称稳定映射到方块纹理。 */
@Composable
fun ModIcon(name: String, modId: String, size: Dp, modifier: Modifier = Modifier) {
    val fabricApi = modId.contains("fabric-api", true) || name.contains("Fabric API", true)
    if (fabricApi) {
        Image(
            painter = painterResource(Res.drawable.m_fabricapi),
            contentDescription = null,
            modifier = modifier.size(size).clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Fit,
        )
        return
    }
    val keys = listOf("fabric", "grass", "anvil", "glowstone", "bookshelf", "blast", "glass", "planks", "dirt")
    val key = keys[(name.hashCode().let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) }) % keys.size]
    BlockIcon(key, size, modifier, radius = 8.dp)
}

@Composable
fun Avatar(account: Account?, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(if (account?.avatar == "bob") Res.drawable.a_bob else Res.drawable.a_steve),
        contentDescription = null,
        modifier = modifier.size(size).clip(CircleShape).background(C.surface3),
        contentScale = ContentScale.Crop,
    )
}

private val remoteCache = ConcurrentHashMap<String, ImageBitmap>()

/**
 * 网络封面统一走 Skia 解码：Modrinth 的图标多为 WebP，
 * javax.imageio 默认不带 WebP 解码器，会全部退化成占位图。
 */
private suspend fun loadRemote(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
    remoteCache[url] ?: runCatching {
        val connection = URI.create(url).toURL().openConnection().apply {
            connectTimeout = 10_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", "AuroraLauncher/0.4 (local launcher)")
        }
        val bytes = connection.getInputStream().use { it.readBytes() }
        org.jetbrains.skia.Image.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()?.also { remoteCache[url] = it }
}

@Composable
fun RemoteImage(
    url: String?,
    modifier: Modifier = Modifier,
    radius: Dp = 10.dp,
    iconSize: Dp = 20.dp,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: Color = C.surface3,
    placeholderTint: Color = C.tx4,
) {
    var bitmap by remember(url) { mutableStateOf(url?.let { remoteCache[it] }) }
    LaunchedEffect(url) {
        if (bitmap == null && !url.isNullOrBlank()) bitmap = loadRemote(url)
    }
    Box(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(placeholder),
        contentAlignment = Alignment.Center,
    ) {
        val b = bitmap
        if (b != null) {
            Image(b, null, Modifier.fillMaxSize(), contentScale = contentScale, filterQuality = FilterQuality.Medium)
        } else {
            Icon(Icons.Outlined.Image, null, tint = placeholderTint, modifier = Modifier.size(iconSize))
        }
    }
}

/** 品牌立方体：单色等距方块，用在侧栏与关于页。 */
@Composable
fun CubeMark(size: Dp = 28.dp, modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val top = Path().apply {
            moveTo(w / 2f, 0f); lineTo(w, h * .25f); lineTo(w / 2f, h * .5f); lineTo(0f, h * .25f); close()
        }
        val left = Path().apply {
            moveTo(0f, h * .25f); lineTo(w / 2f, h * .5f); lineTo(w / 2f, h); lineTo(0f, h * .75f); close()
        }
        val right = Path().apply {
            moveTo(w, h * .25f); lineTo(w / 2f, h * .5f); lineTo(w / 2f, h); lineTo(w, h * .75f); close()
        }
        drawPath(top, color)
        drawPath(left, color.copy(alpha = .72f))
        drawPath(right, color.copy(alpha = .46f))
    }
}

// ---------------------------------------------------------------------------
// 空态 / 弹层 / 滚动
// ---------------------------------------------------------------------------

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    desc: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(C.surface3),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = C.tx3, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, color = C.tx1, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        Text(desc, color = C.tx3, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 17.sp)
        if (action != null) {
            Spacer(Modifier.height(10.dp))
            action()
        }
    }
}

@Composable
fun Modal(
    onDismiss: () -> Unit,
    width: Dp = 520.dp,
    dismissOnOutside: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val reveal by animateFloatAsState(if (shown) 1f else 0f, tween(180), label = "modal")
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x161A22).copy(alpha = 0.30f * reveal))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (dismissOnOutside) onDismiss() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .width(width)
                .graphicsLayer {
                    alpha = reveal
                    scaleX = 0.97f + 0.03f * reveal
                    scaleY = 0.97f + 0.03f * reveal
                    translationY = (1f - reveal) * 10.dp.toPx()
                }
                .shadow(32.dp, RoundedCornerShape(D.r18), ambientColor = C.shadowPop, spotColor = C.shadowPop)
                .clip(RoundedCornerShape(D.r18))
                .background(C.surface)
                .pointerInput(Unit) {},
            content = content,
        )
    }
}

@Composable
fun DialogHeader(
    title: String,
    subtitle: String? = null,
    onClose: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 22.dp, end = 16.dp, top = 18.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, color = C.tx1, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            if (subtitle != null) {
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = C.tx3, fontSize = 11.5.sp, lineHeight = 17.sp)
            }
        }
        if (onClose != null) IconBtn(Icons.Outlined.Close, "关闭", onClose, tint = C.tx3)
    }
}

@Composable
fun VScrollColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val state = rememberScrollState()
    Box(modifier) {
        Column(Modifier.fillMaxSize().verticalScroll(state).padding(end = 8.dp), content = content)
        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(state),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(6.dp),
            style = ScrollbarStyle(
                minimalHeight = 28.dp,
                thickness = 5.dp,
                shape = RoundedCornerShape(3.dp),
                hoverDurationMillis = 250,
                unhoverColor = C.line3,
                hoverColor = C.blue.copy(alpha = .55f),
            ),
        )
    }
}

@Composable
fun LazyScrollArea(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    Box(modifier) {
        LazyColumn(Modifier.fillMaxSize().padding(end = 6.dp), state = state, content = content)
        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(state),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(6.dp),
            style = ScrollbarStyle(
                minimalHeight = 28.dp,
                thickness = 5.dp,
                shape = RoundedCornerShape(3.dp),
                hoverDurationMillis = 250,
                unhoverColor = C.line3,
                hoverColor = C.blue.copy(alpha = .55f),
            ),
        )
    }
}

@Composable
fun KeyCap(text: String) {
    Text(
        text,
        color = C.tx3,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(C.surface2)
            .border(1.dp, C.line, RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/** 虚线卡（新建实例）。 */
fun Modifier.dashedBorder(color: Color, radius: Dp, stroke: Dp = 1.5.dp): Modifier = drawBehind {
    val pathRadius = CornerRadius(radius.toPx())
    val strokeStyle = Stroke(
        width = stroke.toPx(),
        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx())),
    )
    drawRoundRect(color = color, cornerRadius = pathRadius, style = strokeStyle)
}

/** 工具栏样式的小选择器前缀文本，例如「游戏版本」。 */
@Composable
fun InlineLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, color = C.tx3, fontSize = 11.sp, modifier = modifier)
}
