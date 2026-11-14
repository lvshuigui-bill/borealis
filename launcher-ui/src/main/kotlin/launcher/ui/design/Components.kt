package launcher.ui.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import launcher.ui.model.Account
import java.awt.image.BufferedImage
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO

// ---------------------------------------------------------------------------
// 基础按钮
// ---------------------------------------------------------------------------

enum class BtnKind { PRIMARY, SECONDARY, DANGER, RUN, GHOST }

@Composable
fun Btn(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: BtnKind = BtnKind.SECONDARY,
    height: Dp = 40.dp,
    fontSize: Float = 13.5f,
    icon: ImageVector? = null,
    trailing: ImageVector? = null,
    enabled: Boolean = true,
    progress: Float? = null,
    corner: Dp = D.r12,
) {
    val shape = RoundedCornerShape(corner)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            pressed -> .972f
            hovered -> 1.015f
            else -> 1f
        },
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = .72f, stiffness = 520f),
        label = "btnScale",
    )
    val alpha = if (!enabled) 0.42f else 1f
    val bg: Brush = when (kind) {
        BtnKind.PRIMARY -> Brush.linearGradient(
            if (hovered) listOf(Color(0xFF9DB2FF), Color(0xFF4A66FF)) else listOf(C.gradStart, C.gradEnd),
            Offset.Zero,
            Offset(260f, 90f),
        )
        BtnKind.DANGER -> Brush.linearGradient(listOf(C.errGradStart, C.errGradEnd), Offset.Zero, Offset(220f, 80f))
        BtnKind.SECONDARY -> SolidColor(if (hovered) Color(0xFF1B2845) else Color(0xCC111A2E))
        BtnKind.RUN -> SolidColor(if (hovered) Color(0xFF12352F) else Color(0xCC0D2A26))
        BtnKind.GHOST -> SolidColor(if (hovered) C.accBg else Color.Transparent)
    }
    val contentColor = when (kind) {
        BtnKind.PRIMARY -> Color(0xFFF8FAFF)
        BtnKind.DANGER -> Color(0xFFFFF5F6)
        BtnKind.RUN -> C.ok
        BtnKind.SECONDARY -> C.tx1
        BtnKind.GHOST -> C.tx2
    }
    val borderColor = when (kind) {
        BtnKind.PRIMARY -> Color.White.copy(alpha = .18f)
        BtnKind.DANGER -> Color.White.copy(alpha = .14f)
        BtnKind.RUN -> C.ok.copy(alpha = if (hovered) .45f else .24f)
        BtnKind.SECONDARY -> if (hovered) C.strokeStrong else C.strokeInput
        BtnKind.GHOST -> if (hovered) C.acc.copy(alpha = .28f) else Color.Transparent
    }
    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .then(
                if (kind == BtnKind.PRIMARY && enabled) {
                    Modifier.shadow(
                        22.dp,
                        shape,
                        ambientColor = C.accStrong.copy(alpha = .42f),
                        spotColor = C.accStrong.copy(alpha = .5f),
                    )
                } else Modifier
            )
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (kind == BtnKind.PRIMARY) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = .16f),
                            .55f to Color.Transparent,
                        ),
                    ),
            )
        }
        if (progress != null) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .background(Color.White.copy(alpha = 0.20f)),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, null, tint = contentColor, modifier = Modifier.size(if (height <= 30.dp) 13.dp else 16.dp))
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text,
                color = contentColor,
                fontSize = fontSize.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = .1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailing != null) {
                Spacer(Modifier.width(5.dp))
                Icon(trailing, null, tint = contentColor.copy(alpha = .8f), modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
fun PlayBtn(onClick: () -> Unit, modifier: Modifier = Modifier, height: Dp = 40.dp) {
    Btn("启动游戏", onClick, modifier, BtnKind.PRIMARY, height, trailing = Icons.Outlined.ExpandMore, icon = Icons.Filled.PlayArrow)
}

@Composable
fun IconBtn(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    bordered: Boolean = false,
    tint: Color = C.tx3,
    iconSize: Dp = 15.dp,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                when {
                    !enabled -> Color.Transparent
                    hovered -> C.hover
                    bordered -> Color(0xFF151B28)
                    else -> Color.Transparent
                }
            )
            .then(if (bordered) Modifier.border(1.dp, C.strokeInput, shape) else Modifier)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint.copy(alpha = if (enabled) 1f else .4f), modifier = Modifier.size(iconSize))
    }
}

/** 小型文字动作（tb） */
@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, tint: Color = C.tx3) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (hovered) C.accBg else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = tint, modifier = Modifier.size(12.dp))
        Text(text, color = tint, fontSize = T.s115, fontWeight = FontWeight.Medium)
    }
}

// ---------------------------------------------------------------------------
// chip / 状态
// ---------------------------------------------------------------------------

enum class Tone { ACC, OK, WARN, ERR, INFO, DIM }

@Composable
fun Chip(text: String, tone: Tone = Tone.DIM, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val (bg, fg) = when (tone) {
        Tone.ACC -> C.accBg to C.accSoft
        Tone.OK -> C.okBg to C.ok
        Tone.WARN -> C.warnBg to C.warn
        Tone.ERR -> C.errBg to C.err
        Tone.INFO -> C.infoBg to C.info
        Tone.DIM -> C.dimBg to C.tx3
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, fg.copy(alpha = .18f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(11.dp))
        Text(text, color = fg, fontSize = T.s10, fontWeight = FontWeight.SemiBold, maxLines = 1, letterSpacing = .2.sp)
    }
}

@Composable
fun StatusDot(color: Color, glow: Boolean = false, modifier: Modifier = Modifier) {
    Box(modifier.size(10.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color.copy(alpha = .16f)))
        Box(
            Modifier
                .size(if (glow) 6.dp else 5.dp)
                .clip(CircleShape)
                .background(color)
                .then(
                    if (glow) Modifier.shadow(9.dp, CircleShape, ambientColor = color.copy(alpha = .9f), spotColor = color.copy(alpha = .9f))
                    else Modifier,
                ),
        )
    }
}

// ---------------------------------------------------------------------------
// 输入控件
// ---------------------------------------------------------------------------

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    height: Dp = 38.dp,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = C.tx1, fontSize = T.s125),
        cursorBrush = SolidColor(C.acc),
        interactionSource = interaction,
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(12.dp))
            .background(C.inset.copy(alpha = .86f))
            .border(1.dp, if (focused) C.acc.copy(alpha = .72f) else C.strokeInput, RoundedCornerShape(12.dp))
            .then(if (focused) Modifier.shadow(12.dp, RoundedCornerShape(12.dp), ambientColor = C.acc.copy(alpha = .18f), spotColor = C.acc.copy(alpha = .18f)) else Modifier),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxSize().padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Search, null, tint = C.tx4, modifier = Modifier.size(15.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(placeholder, color = C.tx4, fontSize = T.s125, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    inner()
                }
                trailing?.invoke(this)
            }
        },
    )
}

/**
 * 路径输入框：等宽字体 + 内嵌「选择目录」按钮，避免长路径把外置按钮挤出去。
 */
@Composable
fun PathField(
    value: String,
    onValueChange: (String) -> Unit,
    onBrowse: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    height: Dp = 40.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(9.dp))
            .background(C.inset)
            .border(1.dp, if (focused) C.acc.copy(alpha = .6f) else C.strokeInput, RoundedCornerShape(9.dp))
            .padding(start = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = C.tx1, fontSize = T.s115, fontFamily = FontFamily.Monospace),
            cursorBrush = SolidColor(C.acc),
            interactionSource = interaction,
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth()) {
                    if (value.isEmpty()) {
                        Text(placeholder, color = C.tx4, fontSize = T.s115, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    inner()
                }
            },
        )
        Box(Modifier.width(1.dp).height(height - 14.dp).background(C.strokeInput))
        Box(
            Modifier.height(height).width(40.dp).clickable(onClick = onBrowse),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Folder, "选择目录", tint = C.accSoft, modifier = Modifier.size(15.dp))
        }
    }
}

data class SelectOption(val value: String, val label: String, val enabled: Boolean = true)

@Composable
fun SelectField(
    text: String,
    options: List<SelectOption>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 32.dp,
    leading: ImageVector? = null,
    leadingTint: Color = C.info,
    width: Dp? = null,
    enabled: Boolean = true,
    fontSize: Float = 12.5f,
    maxPopupHeight: Dp = 280.dp,
) {
    var open by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(modifier) {
        Row(
            modifier = (if (width != null) Modifier.width(width) else Modifier)
                .height(height)
                .clip(RoundedCornerShape(8.dp))
                .background(C.inset)
                .border(1.dp, if (open || hovered) C.strokeStrong else C.strokeInput, RoundedCornerShape(8.dp))
                .clickable(interactionSource = interaction, indication = null, enabled = enabled) { open = true }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (leading != null) Icon(leading, null, tint = leadingTint, modifier = Modifier.size(14.dp))
            Text(
                text,
                color = if (enabled) C.tx1 else C.tx3,
                fontSize = fontSize.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Outlined.ExpandMore, null, tint = C.tx3, modifier = Modifier.size(13.dp))
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            offset = DpOffset(0.dp, 4.dp),
            modifier = Modifier
                .width(width ?: 190.dp)
                .heightIn(max = maxPopupHeight),
            shape = RoundedCornerShape(12.dp),
            containerColor = C.elev,
            tonalElevation = 0.dp,
            shadowElevation = 18.dp,
            border = BorderStroke(1.dp, C.strokeStrong),
        ) {
            if (options.isEmpty()) {
                MenuItem("暂无可选项", {}, enabled = false)
            } else {
                val scrollState = rememberScrollState()
                // 行高固定 36dp：按整行数计算高度，避免最后一行被切一半。
                val rowHeight = 36.dp
                val maxRows = ((maxPopupHeight - 16.dp).value / rowHeight.value).toInt().coerceAtLeast(3)
                val rows = options.size.coerceIn(1, maxRows)
                val listHeight = rowHeight * rows
                val needsScroll = options.size > rows
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(listHeight),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .height(listHeight)
                            .verticalScroll(scrollState)
                            .padding(end = 7.dp),
                    ) {
                        options.forEach { o ->
                            MenuItem(
                                label = o.label,
                                selected = o.label == text || o.value == text,
                                enabled = o.enabled,
                                onClick = {
                                    open = false
                                    onSelect(o.value)
                                },
                            )
                        }
                    }
                    if (needsScroll) {
                        VerticalScrollbar(
                            adapter = rememberScrollbarAdapter(scrollState),
                            modifier = Modifier.align(Alignment.CenterEnd).height(listHeight).width(5.dp),
                            style = androidx.compose.foundation.ScrollbarStyle(
                                minimalHeight = 24.dp,
                                thickness = 4.dp,
                                shape = RoundedCornerShape(2.dp),
                                hoverDurationMillis = 200,
                                unhoverColor = C.strokeStrong.copy(alpha = .55f),
                                hoverColor = C.acc.copy(alpha = .55f),
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ToggleSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val x by animateDpAsState(if (checked) 18.dp else 3.dp, label = "switch")
    val bg by animateColorAsState(if (checked) C.accStrong else C.strokeStrong, label = "switchBg")
    Box(
        modifier
            .width(38.dp)
            .height(22.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (checked) Brush.horizontalGradient(listOf(C.accStrong, C.acc)) else SolidColor(bg))
            .border(1.dp, if (checked) Color.White.copy(alpha = .14f) else C.strokeInput, RoundedCornerShape(11.dp))
            .clickable { onCheckedChange(!checked) },
    ) {
        Box(
            Modifier
                .offset(x = x, y = 3.dp)
                .size(16.dp)
                .clip(CircleShape)
                .background(if (checked) Color.White else C.tx2)
                .shadow(if (checked) 6.dp else 0.dp, CircleShape),
        )
    }
}

@Composable
fun StepperField(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    range: IntRange = 90..135,
    step: Int = 5,
    suffix: String = "%",
    width: Dp = 112.dp,
    height: Dp = 32.dp,
) {
    var text by remember { mutableStateOf(value.toString()) }
    LaunchedEffect(value) { text = value.toString() }
    Row(
        modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(C.inset)
            .border(1.dp, C.strokeInput, RoundedCornerShape(8.dp))
            .padding(start = 10.dp, end = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = text,
            onValueChange = { t ->
                text = t
                t.trim().toIntOrNull()?.let { v -> if (v in range) onValueChange(v) }
            },
            singleLine = true,
            textStyle = TextStyle(color = C.tx1, fontSize = T.s12, fontFamily = FontFamily.Monospace),
            cursorBrush = SolidColor(C.acc),
            modifier = Modifier.height(20.dp).weight(1f, fill = false),
        )
        Text(suffix, color = C.tx4, fontSize = T.s11, modifier = Modifier.padding(start = 3.dp))
        Spacer(Modifier.weight(1f))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 2.dp, bottom = 2.dp),
        ) {
            StepArrow(up = true, enabled = value < range.last) { onValueChange((value + step).coerceIn(range)) }
            StepArrow(up = false, enabled = value > range.first) { onValueChange((value - step).coerceIn(range)) }
        }
    }
}

@Composable
private fun StepArrow(up: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .width(18.dp)
            .height(11.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (enabled) C.inset else Color.Transparent)
            .border(1.dp, if (enabled) C.strokeInput else Color.Transparent, RoundedCornerShape(4.dp))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (up) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            null,
            tint = if (enabled) C.tx3 else C.tx4,
            modifier = Modifier.size(10.dp),
        )
    }
}

@Composable
fun CheckBox(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier
            .size(16.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (checked) C.accStrong else C.dimBg)
            .border(1.dp, if (checked) C.acc.copy(alpha = .8f) else C.strokeStrong, RoundedCornerShape(5.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(10.dp))
    }
}

@Composable
fun RadioDot(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(14.dp)
            .clip(CircleShape)
            .border(1.5.dp, if (selected) C.acc else Color(0xFF33405A), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(7.dp).clip(CircleShape).background(C.acc))
    }
}

data class SegOption(val value: String, val label: String, val icon: ImageVector? = null)

@Composable
fun Segmented(options: List<SegOption>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(C.inset.copy(alpha = .8f))
            .border(1.dp, C.strokeInput, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { o ->
            val on = o.value == selected
            Row(
                Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (on) Brush.horizontalGradient(listOf(C.accBgStrong, C.accBg)) else SolidColor(Color.Transparent))
                    .border(1.dp, if (on) C.acc.copy(alpha = .22f) else Color.Transparent, RoundedCornerShape(9.dp))
                    .clickable { onSelect(o.value) }
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (o.icon != null) Icon(o.icon, null, tint = if (on) C.accSoft else C.tx3, modifier = Modifier.size(13.dp))
                Text(o.label, color = if (on) Color(0xFFC9D6FF) else C.tx3, fontSize = T.s12, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 菜单
// ---------------------------------------------------------------------------

@Composable
fun MenuSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .shadow(30.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(C.elev)
            .border(1.dp, C.strokeStrong, RoundedCornerShape(16.dp))
            .padding(6.dp),
        content = content,
    )
}

@Composable
fun MenuItem(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    danger: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean = true,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val fg = when {
        !enabled -> C.tx4
        danger -> C.err
        else -> C.tx1
    }
    Row(
        modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (hovered || selected) C.accBg else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = if (danger) C.err else if (enabled) C.tx3 else C.tx4, modifier = Modifier.size(14.dp))
        Text(label, color = fg, fontSize = T.s125, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        trailing?.invoke(this)
    }
}

@Composable
fun MenuHeader(text: String) {
    Text(text, color = C.tx4, fontSize = T.s11, modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 3.dp))
}

@Composable
fun MenuDivider() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp).height(1.dp).background(C.strokeInput))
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
// 进度 / 分割
// ---------------------------------------------------------------------------

@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier, height: Dp = 4.dp, color: Color = C.acc) {
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(C.strokeInput),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(height / 2))
                .background(if (color == C.acc) Brush.horizontalGradient(listOf(C.gradStart, C.gradEnd)) else SolidColor(color)),
        )
    }
}

@Composable
fun Divider(modifier: Modifier = Modifier, color: Color = C.strokeInput) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun VDivider(height: Dp = 18.dp) {
    Box(Modifier.width(1.dp).height(height).background(C.strokeInput))
}

// ---------------------------------------------------------------------------
// 图标 / 图片
// ---------------------------------------------------------------------------

/** 官方原版方块立体图（原型 base64 资产，来自本机 1.21.11 官方 jar 渲染） */
@Composable
fun BlockIcon(key: String, size: Dp, modifier: Modifier = Modifier, radius: Dp = 10.dp) {
    val safe = when (key) {
        "grass", "planks", "glowstone", "bookshelf", "tnt", "dirt", "fabric", "anvil", "blast", "glass" -> key
        else -> "grass"
    }
    Image(
        painter = painterResource("icons/b-$safe.png"),
        contentDescription = null,
        modifier = modifier.size(size).clip(RoundedCornerShape(radius)),
        contentScale = ContentScale.Fit,
    )
}

@Composable
fun FabricApiIcon(size: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource("icons/m-fabricapi.png"),
        contentDescription = null,
        modifier = modifier.size(size),
        contentScale = ContentScale.Fit,
    )
}

@Composable
fun Avatar(account: Account?, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    val file = if (account?.avatar == "bob") "a-bob" else "a-steve"
    Image(
        painter = painterResource("icons/$file.png"),
        contentDescription = null,
        modifier = modifier.size(size).clip(CircleShape).background(Color(0xFF131A28)),
        contentScale = ContentScale.Crop,
    )
}

private val remoteCache = ConcurrentHashMap<String, ImageBitmap>()

private suspend fun loadRemote(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
    remoteCache[url] ?: runCatching {
        val img: BufferedImage = ImageIO.read(URL(url))
        img?.toComposeImageBitmap()
    }.getOrNull()?.also { remoteCache[url] = it }
}

@Composable
fun RemoteImage(
    url: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    radius: Dp = 10.dp,
    iconSize: Dp = 20.dp,
    contentScale: ContentScale = ContentScale.Crop,
) {
    var bitmap by remember(url) { mutableStateOf(url?.let { remoteCache[it] }) }
    LaunchedEffect(url) {
        if (bitmap == null && !url.isNullOrBlank()) bitmap = loadRemote(url)
    }
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(C.inset),
        contentAlignment = Alignment.Center,
    ) {
        val b = bitmap
        if (b != null) {
            Image(b, null, Modifier.fillMaxSize(), contentScale = contentScale, filterQuality = FilterQuality.Medium)
        } else {
            Icon(Icons.Outlined.Image, null, tint = Color(0xFF55617A), modifier = Modifier.size(iconSize))
        }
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
            Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(C.accBgStrong, C.cyan.copy(alpha = .06f))))
                .border(1.dp, C.acc.copy(alpha = .18f), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = C.tx4, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = C.tx1, fontSize = T.s14, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(desc, color = C.tx3, fontSize = T.s12, textAlign = TextAlign.Center, lineHeight = 18.sp)
        if (action != null) {
            Spacer(Modifier.height(14.dp))
            action()
        }
    }
}

@Composable
fun Modal(
    onDismiss: () -> Unit,
    width: Dp = 560.dp,
    dismissOnOutside: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = .58f))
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
                .shadow(42.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(C.elev)
                .border(1.dp, C.strokeStrong, RoundedCornerShape(24.dp))
                .pointerInput(Unit) { },
            content = content,
        )
    }
}

@Composable
fun DialogHeader(title: String, subtitle: String? = null, onClose: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = C.tx1, fontSize = T.s15, fontWeight = FontWeight.Bold)
            if (subtitle != null) {
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = C.tx3, fontSize = T.s115, lineHeight = 17.sp)
            }
        }
        if (onClose != null) IconBtn(Icons.Outlined.Close, "关闭", onClose, tint = C.tx4)
    }
}

@Composable
fun DialogFooter(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        content = content,
    )
}

@Composable
fun VScrollColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberScrollState()
    Box(modifier) {
        Column(Modifier.fillMaxSize().verticalScroll(state).padding(end = 8.dp), content = content)
        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(state),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(6.dp),
            style = androidx.compose.foundation.ScrollbarStyle(
                minimalHeight = 28.dp,
                thickness = 5.dp,
                shape = RoundedCornerShape(3.dp),
                hoverDurationMillis = 250,
                unhoverColor = C.strokeStrong.copy(alpha = .6f),
                hoverColor = C.acc.copy(alpha = .55f),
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
            style = androidx.compose.foundation.ScrollbarStyle(
                minimalHeight = 28.dp,
                thickness = 5.dp,
                shape = RoundedCornerShape(3.dp),
                hoverDurationMillis = 250,
                unhoverColor = C.strokeStrong.copy(alpha = .6f),
                hoverColor = C.acc.copy(alpha = .55f),
            ),
        )
    }
}

/** 表格/卡片里的无边框小图标 */
@Composable
fun MiniIcon(icon: ImageVector, tint: Color = C.tx3, size: Dp = 14.dp) {
    Icon(icon, null, tint = tint, modifier = Modifier.size(size))
}

/** 单行说明 + 图标 */
@Composable
fun Hint(icon: ImageVector, text: String, tint: Color = C.tx3, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
        Text(text, color = tint, fontSize = T.s115, lineHeight = 17.sp)
    }
}

/** 页面内的小标题（f-label） */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, color = C.tx3, fontSize = T.s11, letterSpacing = 1.5.sp, modifier = modifier)
}

@Composable
fun BoxScope.LoadingVeil(visible: Boolean) {
    if (!visible) return
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
        androidx.compose.material3.CircularProgressIndicator(
            modifier = Modifier.size(26.dp),
            color = C.acc,
            strokeWidth = 2.dp,
        )
    }
}

@Composable
fun KeyHint(text: String) {
    Text(
        text,
        color = C.tx4,
        fontSize = T.s10,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(C.inset)
            .border(1.dp, C.strokeInput, RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}
