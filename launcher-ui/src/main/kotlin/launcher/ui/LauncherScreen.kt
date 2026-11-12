package launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.core.LauncherPaths

@Composable
fun LauncherScreen(model: LauncherModel = remember { LauncherModel() }) {
    val s by model.state.collectAsState()
    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("MC Launcher", style = MaterialTheme.typography.h5)
                Spacer(Modifier.width(12.dp))
                Text("数据目录: ${LauncherPaths.dataDir()}", color = Color.Gray, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { model.refresh() }) { Text("刷新列表") }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = s.selected,
                    onValueChange = { model.selectVersion(it) },
                    label = { Text("游戏版本") },
                    modifier = Modifier.width(240.dp),
                    readOnly = s.busy != null,
                )
                Spacer(Modifier.width(8.dp))
                if (s.latestRelease.isNotBlank()) {
                    TextButton(onClick = { model.selectVersion(s.latestRelease) }) {
                        Text("用最新正式版 ${s.latestRelease}")
                    }
                }
                s.busy?.let { busy ->
                    Spacer(Modifier.width(8.dp))
                    CircularProgressIndicator(
                        Modifier.height(18.dp).width(18.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(busy, color = Color.Gray, fontSize = 13.sp)
                }
            }

            s.info?.let { info ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("所需 Java: ${s.requiredJava}")
                    Spacer(Modifier.width(16.dp))
                    val java = s.javaInstall
                    if (java != null) {
                        Text("✔ ${java.source} @ ${java.home}", color = Color(0xFF2E7D32))
                    } else {
                        Text("✘ 本地未找到 Java ${s.requiredJava}", color = Color(0xC62828))
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = { model.ensureJava() }) { Text("下载 Temurin JRE") }
                    }
                    Spacer(Modifier.width(16.dp))
                    Text(
                        "libraries ${info.libraries.size} · assets ${s.assetCount}",
                        color = Color.Gray,
                        fontSize = 13.sp,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { model.install() },
                    enabled = s.info != null && s.busy == null,
                ) { Text("下载游戏文件") }
                Spacer(Modifier.width(16.dp))
                val p = s.progress
                if (p != null && p.total > 0) {
                    Box(Modifier.width(320.dp).height(18.dp)) {
                        LinearProgressIndicator(
                            progress = p.bytesDone.toFloat() / p.bytesTotal.coerceAtLeast(1L),
                            modifier = Modifier.matchParentSize(),
                        )
                        Text(
                            "${p.finished}/${p.total} 文件 · ${fmt(p.bytesDone)}/${fmt(p.bytesTotal)}",
                            modifier = Modifier.align(Alignment.Center),
                            fontSize = 11.sp,
                        )
                    }
                    if (p.failed > 0) {
                        Spacer(Modifier.width(8.dp))
                        Text("失败 ${p.failed}", color = Color(0xC62828))
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { model.launch() },
                    enabled = s.installed && s.javaInstall != null && s.busy == null,
                ) { Text("启动游戏") }
                s.status?.let {
                    Spacer(Modifier.width(16.dp))
                    Text(it, color = Color.Gray, fontSize = 13.sp)
                }
            }

            s.error?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("⚠ $it", color = Color(0xC62828), fontSize = 13.sp)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { model.dismissError() }) { Text("关闭") }
                }
            }

            Text("运行日志（stdout / stderr，最近 ${s.lines.size} 行）", fontSize = 13.sp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF1E1E1E))
                    .padding(10.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (s.lines.isEmpty()) {
                        Text("（暂无输出）", color = Color.Gray, fontSize = 12.sp)
                    } else {
                        s.lines.forEach { line ->
                            Text(
                                line,
                                color = if (line.startsWith("[ERR]")) Color(0xFFE57373) else Color(0xFFD0D0D0),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun fmt(bytes: Long): String = when {
    bytes >= 1048576 -> "%.1f MB".format(bytes / 1048576.0)
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
