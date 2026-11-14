package launcher.download

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import launcher.core.Http

/**
 * 并发下载队列 + 逐文件 SHA-1 校验（开发文档第 4 章）。
 *
 * - 协程 + Dispatchers.IO，全局并发数受 [maxConcurrent] 限制；
 * - 流式写入 `.part` 临时文件，完成后校验 SHA-1 再原子改名；
 * - **SHA-1 校验是硬性环节**：不一致 → 删除重试，不是一句警告；
 * - 已存在且校验通过的文件直接跳过（幂等安装，多版本共享 libraries/assets）；
 * - 状态通过 [states] / [progress] 两个 StateFlow 暴露，UI 只消费、不做阻塞 I/O。
 */
class DownloadManager(
    private val maxConcurrent: Int = 8,
    private val maxAttempts: Int = 3,
) {

    sealed interface TaskState {
        data object Pending : TaskState
        data class Downloading(val bytes: Long) : TaskState
        data object Verifying : TaskState
        data class Done(val skipped: Boolean) : TaskState
        data class Failed(val message: String) : TaskState
    }

    data class Task(
        val label: String,
        val url: String,
        val dest: Path,
        val sha1: String? = null,
        val size: Long? = null,
    )

    data class FailedTask(val task: Task, val message: String)

    data class Progress(
        val total: Int = 0,
        val finished: Int = 0,
        val skipped: Int = 0,
        val failed: Int = 0,
        val bytesDone: Long = 0,
        val bytesTotal: Long = 0,
    )

    private val _states = MutableStateFlow<Map<String, TaskState>>(emptyMap())
    val states: StateFlow<Map<String, TaskState>> = _states.asStateFlow()

    private val _progress = MutableStateFlow(Progress())
    val progress: StateFlow<Progress> = _progress.asStateFlow()

    /** 下载一批任务；返回失败列表（为空表示全部成功或已存在）。调用方需在协程上下文中执行。 */
    suspend fun downloadAll(tasks: List<Task>): List<FailedTask> {
        if (tasks.isEmpty()) return emptyList()
        _states.value = tasks.associate { it.label to TaskState.Pending }
        _progress.value = Progress(
            total = tasks.size,
            bytesTotal = tasks.sumOf { it.size ?: 0L },
        )
        return coroutineScope {
            val semaphore = Semaphore(maxConcurrent)
            val results = tasks.map { task ->
                async {
                    // 无条件切到 IO 池：调用方可能来自 Main 调度器（UI），阻塞 I/O 绝不允许碰 UI 线程
                    semaphore.withPermit { withContext(Dispatchers.IO) { downloadOne(task) } }
                }
            }
            results.awaitAll().filterNotNull()
        }
    }

    private suspend fun downloadOne(task: Task): FailedTask? {
        // 1) 幂等跳过：已存在且校验通过
        if (Files.exists(task.dest)) {
            val ok = task.sha1.isNullOrBlank() || Sha1.of(task.dest).equals(task.sha1, ignoreCase = true)
            if (ok) {
                setState(task, TaskState.Done(skipped = true))
                advanceProgress(task, skipped = true)
                return null
            }
        }
        // 2) 下载 + 校验，失败重试
        val part = task.dest.resolveSibling(task.dest.fileName.toString() + ".part")
        var lastError = "unknown error"
        repeat(maxAttempts) { attempt ->
            try {
                setState(task, TaskState.Downloading(0))
                var reported = 0L
                val total = Http.streamToFile(task.url, part) { received ->
                    // 每 1MB 回调一次；StateFlow 的合并机制保证 UI 不会被高频更新打爆
                    setState(task, TaskState.Downloading(received))
                    val delta = (received - reported).coerceAtLeast(0)
                    if (delta > 0) _progress.update { p -> p.copy(bytesDone = p.bytesDone + delta) }
                    reported = received
                }
                val tail = (total - reported).coerceAtLeast(0)
                if (tail > 0) _progress.update { p -> p.copy(bytesDone = p.bytesDone + tail) }
                setState(task, TaskState.Verifying)
                if (!task.sha1.isNullOrBlank()) {
                    val actual = Sha1.of(part)
                    if (!actual.equals(task.sha1, ignoreCase = true)) {
                        Files.deleteIfExists(part)
                        lastError = "SHA-1 不匹配: 期望 ${task.sha1}，实际 $actual"
                        delay(500L * attempt)
                        return@repeat
                    }
                }
                Files.move(part, task.dest, StandardCopyOption.REPLACE_EXISTING)
                setState(task, TaskState.Done(skipped = false))
                advanceProgress(task, skipped = false)
                return null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e.message ?: e.toString()
                runCatching { Files.deleteIfExists(part) }
                delay(500L * attempt)
            }
        }
        runCatching { Files.deleteIfExists(part) }
        setState(task, TaskState.Failed(lastError))
        _progress.update { it.copy(failed = it.failed + 1) }
        return FailedTask(task, lastError)
    }

    private fun setState(task: Task, state: TaskState) {
        // 注意：map + (key to value) 才是"写入"；apply { k to v } 只会构造 Pair 而不落库（历史 bug）
        _states.update { m -> m + (task.label to state) }
    }

    private fun advanceProgress(task: Task, skipped: Boolean) {
        _progress.update { p ->
            p.copy(
                finished = p.finished + 1,
                skipped = p.skipped + if (skipped) 1 else 0,
                bytesDone = p.bytesDone + if (skipped) (task.size ?: 0L) else 0L,
            )
        }
    }
}
