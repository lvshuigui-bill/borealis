package launcher.jre

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.util.LinkedHashSet
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import launcher.core.Http
import launcher.core.JavaVersions
import launcher.core.Os
import launcher.core.PathUtils

data class JavaInstall(
    val home: Path,
    val major: Int,
    val versionLine: String,
    val source: Source,
) {
    enum class Source { POOL, SYSTEM }

    val javaExecutable: Path
        get() = home.resolve("bin").resolve(if (Os.current() == Os.WINDOWS) "java.exe" else "java")
}

/**
 * JRE 多版本管理（开发文档第 3 章）：
 *
 * 1. 权威所需版本来自 version.json 的 `javaVersion.majorVersion`（调用方传入）；
 * 2. 查找顺序：本地 JRE 池（<dataDir>/jre/java<NN>）→ 系统已装 JDK/JRE；
 * 3. 缺失时按需下载 Eclipse Temurin JRE（GPLv2 + Classpath Exception，可免费再分发；
 *    合规红线：不使用 Oracle 构建）。
 */
class JreManager(private val dataDir: Path) {

    private val poolRoot = dataDir.resolve("jre")

    fun poolHomeFor(major: Int): Path = poolRoot.resolve("java$major")

    /** 扫描本地 JRE 池 */
    suspend fun listPool(): List<JavaInstall> {
        if (!Files.isDirectory(poolRoot)) return emptyList()
        return PathUtils.list(poolRoot)
            .filter { it.fileName.toString().startsWith("java") }
            .mapNotNull { probe(it, JavaInstall.Source.POOL) }
            .sortedBy { it.major }
    }

    /** 探测一个目录是否为可用 JRE：跑 `java -version` 并解析 major */
    suspend fun probe(home: Path, source: JavaInstall.Source): JavaInstall? = withContext(Dispatchers.IO) {
        val exe = home.resolve("bin").resolve(if (Os.current() == Os.WINDOWS) "java.exe" else "java")
        if (!Files.isRegularFile(exe)) return@withContext null
        try {
            val p = ProcessBuilder(exe.toString(), "-version").redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readText()
            if (!p.waitFor(15, TimeUnit.SECONDS)) return@withContext null
            val major = JavaVersions.parseMajorFromVersionOutput(out) ?: return@withContext null
            JavaInstall(home, major, out.lineSequence().firstOrNull().orEmpty(), source)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /** 检测系统已安装的 Java（JAVA_HOME、常见安装目录、PATH 上的 java） */
    suspend fun detectSystem(): List<JavaInstall> = withContext(Dispatchers.IO) {
        val homes = LinkedHashSet<Path>()
        System.getenv("JAVA_HOME")?.let { homes.add(Paths.get(it)) }
        for (base in listOf(
            Paths.get("/usr/lib/jvm"),
            Paths.get("/Library/Java/JavaVirtualMachines"),
            Paths.get("C:/Program Files/Java"),
        )) {
            PathUtils.list(base).filter { Files.isDirectory(it) }.forEach { homes.add(it) }
        }
        try {
            val p = ProcessBuilder("which", "java").start()
            val line = p.inputStream.bufferedReader().readLine()?.trim()
            p.waitFor(5, TimeUnit.SECONDS)
            if (!line.isNullOrEmpty()) {
                var path = Paths.get(line)
                runCatching { path = Files.readSymbolicLink(path) }
                path.parent?.parent?.let { homes.add(it) } // .../bin/java → 安装根
            }
        } catch (_: Exception) {
        }
        homes.mapNotNull { probe(it, JavaInstall.Source.SYSTEM) }.distinctBy { it.major }.sortedBy { it.major }
    }

    /** 查找指定 major 版本的 Java：池优先，其次系统；找不到返回 null */
    suspend fun findJava(major: Int): JavaInstall? {
        listPool().firstOrNull { it.major == major }?.let { return it }
        return detectSystem().firstOrNull { it.major == major }
    }

    /**
     * 确保拥有指定 major 版本的 JRE；本地/系统都没有时下载 Temurin 并放入池。
     * 抛出 [IllegalStateException] 表示彻底失败。
     */
    suspend fun ensureJava(major: Int, onLine: (String) -> Unit = {}): JavaInstall {
        findJava(major)?.let { return it }
        onLine("本地与系统均未找到 Java $major，开始按需下载 Temurin JRE ...")
        installTemurin(major, onLine)
        return listPool().firstOrNull { it.major == major }
            ?: error("Temurin JRE $major 安装后仍未被探测到: " + poolHomeFor(major))
    }

    // ---------- Temurin 按需下载 ----------

    private fun temurinTarget(): Pair<String, String> = when {
        Os.current() == Os.WINDOWS -> "windows" to (if (Os.isArm64()) "aarch64" else "x64")
        Os.current() == Os.MACOS -> "mac" to (if (Os.isArm64()) "aarch64" else "x64")
        else -> "linux" to (if (Os.isArm64()) "aarch64" else "x64")
    }

    private suspend fun installTemurin(major: Int, onLine: (String) -> Unit) {
        val (osName, arch) = temurinTarget()
        val api = "https://api.adoptium.net/v3/binary/latest/$major/ga/$osName/$arch/jre/hotspot/normal/eclipse"
        val dest = poolHomeFor(major)
        val tmpRoot = dataDir.resolve("jre-tmp").resolve("temurin-$major")
        Files.createDirectories(tmpRoot)
        val archive = tmpRoot.resolve(if (Os.current() == Os.WINDOWS) "temurin.zip" else "temurin.tar.gz")
        val unpack = tmpRoot.resolve("unpack")
        Files.createDirectories(unpack)

        onLine("下载 Temurin JRE $major ($osName/$arch) ...")
        Http.streamToFile(api, archive) { b -> onLine("  已下载 ${"%.1f".format(b / 1048576.0)} MB") }
        onLine("解包 ...")
        withContext(Dispatchers.IO) {
            if (Os.current() == Os.WINDOWS) {
                unzip(archive, unpack)
            } else {
                val p = ProcessBuilder("tar", "-xzf", archive.toString(), "-C", unpack.toString()).start()
                val err = p.errorStream.bufferedReader().readText()
                if (!p.waitFor(10, TimeUnit.MINUTES)) {
                    p.destroyForcibly()
                    throw IllegalStateException("tar 解包超时")
                }
                require(p.exitValue() == 0) { "tar 解包失败: $err" }
            }
            // 归档内通常是单层目录（jdk-<ver>-jre/...），取包含 bin 的那个
            val jreHome = unpack.toFile().listFiles()?.firstOrNull { f ->
                f.isDirectory && Files.isDirectory(f.toPath().resolve("bin"))
            } ?: run {
                PathUtils.deleteDirRecursive(tmpRoot)
                throw IllegalStateException("Temurin 归档中未找到 JRE 目录")
            }
            if (Files.exists(dest)) PathUtils.deleteDirRecursive(dest)
            Files.move(jreHome.toPath(), dest, StandardCopyOption.ATOMIC_MOVE)
            PathUtils.deleteDirRecursive(tmpRoot)
        }
        onLine("Temurin JRE $major 已放入本地池: $dest")
    }

    private fun unzip(archive: Path, dest: Path) {
        ZipInputStream(Files.newInputStream(archive)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val out = dest.resolve(entry.name).normalize()
                require(out.startsWith(dest)) { "非法 zip 条目: ${entry.name}" }
                if (entry.isDirectory) {
                    Files.createDirectories(out)
                } else {
                    out.parent?.let { Files.createDirectories(it) }
                    Files.newOutputStream(out).use { o -> zis.copyTo(o) }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }
}
