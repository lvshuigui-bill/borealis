package launcher.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.shadow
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
// 容器
// ---------------------------------------------------------------------------

@Composable
fun SurfaceCard(modifier: Modifier = Modifier, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(D.r16))
            .background(C.surface)
            .border(1.dp, C.line, RoundedCornerShape(D.r16))
            .padding(padding),
        content = content,
    )
}

@Composable
fun Divider(modifier: Modifier = Modifier, color: Color = C.line) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun VDivider(height: Dp = 16.dp) {
    Box(Modifier.width(1.dp).height(height).background(C.line))
}

// ---------------------------------------------------------------------------
// 按钮
// ---------------------------------------------------------------------------

enum class BtnKind { PRIMARY, SECONDARY, GHOST, DANGER }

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
    val shape = RoundedCornerShape(D.r10)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg = when (kind) {
        BtnKind.PRIMARY -> if (hovered) C.blue600 else C.blue
        BtnKind.SECONDARY -> if (hovered) C.surface3 else C.surface
        BtnKind.GHOST -> if (hovered) C.surface3 else Color.Transparent
        BtnKind.DANGER -> if (hovered) Color(0xFFA82F2F) else C.err
    }
    val fg = when (kind) {
        BtnKind.PRIMARY, BtnKind.DANGER -> Color.White
        BtnKind.SECONDARY -> C.tx1
        BtnKind.GHOST -> C.tx2
    }
    Box(
        modifier
            .height(height)
            .clip(shape)
            .background(bg)
            .then(
                if (kind == BtnKind.SECONDARY) Modifier.border(1.dp, if (hovered) C.line3 else C.line2, shape)
                else Modifier,
            )
            .then(
                if (kind == BtnKind.PRIMARY) Modifier.shadow(1.dp, shape)
                else Modifier,
            )
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = if (height <= 30.dp) 10.dp else 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (progress != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(Color.White.copy(alpha = .22f))
                    .fillMaxWidth(progress.coerceIn(0f, 1f)),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, null, tint = fg.copy(alpha = if (enabled) 1f else .45f), modifier = Modifier.size(if (height <= 30.dp) 13.dp else 15.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text,
                color = fg.copy(alpha = if (enabled) 1f else .45f),
                fontSize = fontSize.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailing != null) {
                Spacer(Modifier.width(4.dp))
                Icon(trailing, null, tint = fg.copy(alpha = .75f), modifier = Modifier.size(12.dp))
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
    val shape = RoundedCornerShape(D.r8)
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(
                when {
                    !enabled -> Color.Transparent
                    hovered -> C.surface3
                    bordered -> C.surface
                    else -> Color.Transparent
                },
            )
            .then(if (bordered) Modifier.border(1.dp, C.line2, shape) else Modifier)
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
    tint: Color = C.blue700,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        modifier
            .clip(RoundedCornerShape(D.r6))
            .background(if (hovered) C.blue50 else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = tint, modifier = Modifier.size(12.dp))
        Text(text, color = tint, fontSize = T.s115, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------------------
// 标签 / 状态
// ---------------------------------------------------------------------------

enum class Tone { BLUE, OK, WARN, ERR, GRAY }

@Composable
fun Chip(text: String, tone: Tone = Tone.GRAY, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val (bg, fg) = when (tone) {
        Tone.BLUE -> C.blue50 to C.blue700
        Tone.OK -> C.okBg to C.ok
        Tone.WARN -> C.warnBg to C.warn
        Tone.ERR -> C.errBg to C.err
        Tone.GRAY -> C.surface3 to C.tx2
    }
    Row(
        modifier
            .clip(RoundedCornerShape(D.r6))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(11.dp))
        Text(text, color = fg, fontSize = T.s10, fontWeight = FontWeight.SemiBold, maxLines = 1)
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
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = C.tx1, fontSize = T.s125),
        cursorBrush = SolidColor(C.blue),
        interactionSource = interaction,
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(D.r8))
            .background(C.surface)
            .border(1.dp, if (focused) C.blue else C.line2, RoundedCornerShape(D.r8)),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(Icons.Outlined.Search, null, tint = C.tx3, modifier = Modifier.size(14.dp))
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

data class SelectOption(val value: String, val label: String, val enabled: Boolean = true)

@Composable
fun SelectField(
    text: String,
    options: List<SelectOption>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 140.dp,
    height: Dp = 32.dp,
    enabled: Boolean = true,
    fontSize: Float = 12f,
) {
    var open by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(modifier) {
        Row(
            Modifier
                .width(width)
                .height(height)
                .clip(RoundedCornerShape(D.r8))
                .background(C.surface)
                .border(1.dp, if (open || hovered) C.line3 else C.line2, RoundedCornerShape(D.r8))
                .clickable(interactionSource = interaction, indication = null, enabled = enabled) { open = true }
                .padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
            modifier = Modifier.width(width).heightIn(max = 300.dp),
            shape = RoundedCornerShape(D.r10),
            containerColor = C.surface,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, C.line),
        ) {
            options.forEach { o ->
                MenuItem(o.label, { open = false; onSelect(o.value) }, selected = o.label == text, enabled = o.enabled)
            }
        }
    }
}

@Composable
fun ToggleSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .width(32.dp)
            .height(18.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (checked) C.blue else C.line3)
            .clickable { onCheckedChange(!checked) },
    ) {
        Box(
            Modifier
                .padding(start = if (checked) 16.dp else 2.dp, top = 2.dp)
                .size(14.dp)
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
            .size(16.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (checked) C.blue else C.surface)
            .border(1.dp, if (checked) C.blue else C.line3, RoundedCornerShape(4.dp))
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(10.dp))
    }
}

data class SegOption(val value: String, val label: String, val icon: ImageVector? = null)

@Composable
fun Segmented(options: List<SegOption>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(D.r8))
            .background(C.surface3)
            .border(1.dp, C.line, RoundedCornerShape(D.r8))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { o ->
            val on = o.value == selected
            Row(
                Modifier
                    .clip(RoundedCornerShape(D.r6))
                    .background(if (on) C.surface else Color.Transparent)
                    .then(if (on) Modifier.shadow(1.dp, RoundedCornerShape(D.r6)) else Modifier)
                    .clickable { onSelect(o.value) }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (o.icon != null) Icon(o.icon, null, tint = if (on) C.blue else C.tx3, modifier = Modifier.size(13.dp))
                Text(o.label, color = if (on) C.tx1 else C.tx3, fontSize = T.s115, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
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

// ---------------------------------------------------------------------------
// 菜单
// ---------------------------------------------------------------------------

@Composable
fun MenuSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .shadow(12.dp, RoundedCornerShape(D.r12), ambientColor = Color(0x1A161A22), spotColor = Color(0x1A161A22))
            .clip(RoundedCornerShape(D.r12))
            .background(C.surface)
            .border(1.dp, C.line, RoundedCornerShape(D.r12))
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
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(RoundedCornerShape(D.r6))
            .background(if (hovered || selected) C.blue50 else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = if (danger) C.err else C.tx3, modifier = Modifier.size(14.dp))
        Text(
            label,
            color = when {
                !enabled -> C.tx4
                danger -> C.err
                else -> C.tx1
            },
            fontSize = T.s125,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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

@Composable
fun BlockIcon(key: String, size: Dp, modifier: Modifier = Modifier, radius: Dp = 10.dp) {
    val safe = when (key) {
        "grass", "planks", "glowstone", "bookshelf", "tnt", "dirt", "fabric", "anvil", "blast", "glass" -> key
        else -> "grass"
    }
    Image(
        painter = painterResource("icons/b-" + safe + ".png"),
        contentDescription = null,
        modifier = modifier.size(size).clip(RoundedCornerShape(radius)),
        contentScale = ContentScale.Fit,
    )
}

@Composable
fun Avatar(account: Account?, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    val file = if (account?.avatar == "bob") "a-bob" else "a-steve"
    Image(
        painter = painterResource("icons/" + file + ".png"),
        contentDescription = null,
        modifier = modifier.size(size).clip(CircleShape).background(C.surface3),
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
            .clip(RoundedCornerShape(radius))
            .background(C.surface3),
        contentAlignment = Alignment.Center,
    ) {
        val b = bitmap
        if (b != null) {
            Image(b, null, Modifier.fillMaxSize(), contentScale = contentScale, filterQuality = FilterQuality.Medium)
        } else {
            Icon(Icons.Outlined.Image, null, tint = C.tx4, modifier = Modifier.size(iconSize))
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
            Modifier.size(52.dp).clip(RoundedCornerShape(D.r14)).background(C.surface3),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = C.tx3, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(13.dp))
        Text(title, color = C.tx1, fontSize = T.s14, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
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
    width: Dp = 520.dp,
    dismissOnOutside: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x52000000))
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
                .shadow(24.dp, RoundedCornerShape(D.r16), ambientColor = Color(0x1A161A22), spotColor = Color(0x1A161A22))
                .clip(RoundedCornerShape(D.r16))
                .background(C.surface)
                .border(1.dp, C.line, RoundedCornerShape(D.r16))
                .pointerInput(Unit) {},
            content = content,
        )
    }
}

@Composable
fun DialogHeader(title: String, subtitle: String? = null, onClose: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = C.tx1, fontSize = T.s15, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = C.tx3, fontSize = T.s115, lineHeight = 17.sp)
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
            style = androidx.compose.foundation.ScrollbarStyle(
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
            style = androidx.compose.foundation.ScrollbarStyle(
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

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, color = C.tx3, fontSize = T.s11, fontWeight = FontWeight.SemiBold, letterSpacing = .4.sp, modifier = modifier)
}
