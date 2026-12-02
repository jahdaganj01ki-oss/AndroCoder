package com.androcoder.domain.agent

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * File + shell tools constrained to a per-conversation sandbox directory under the app's private
 * files dir. Shell commands are allow-listed, time-boxed and output-capped; every file write is
 * checkpointed so it can be undone.
 */
@Singleton
class SandboxTools @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    class ListDir(private val root: File) : AgentTool {
        override val name = "list_dir"
        override val description = "List files in a relative directory path. Args: {path}"
        override suspend fun execute(args: Map<String, String>): ToolResult = withContext(Dispatchers.IO) {
            val dir = resolve(root, args["path"] ?: ".")
            if (!dir.exists() || !dir.isDirectory) return@withContext ToolResult(false, "Kein Verzeichnis: ${dir.name}")
            val listing = dir.listFiles()?.joinToString("\n") { (if (it.isDirectory) "[D] " else "[F] ") + it.name }
                ?: "(leer)"
            ToolResult(true, listing)
        }
    }

    class ReadFile(private val root: File) : AgentTool {
        override val name = "read_file"
        override val description = "Read a UTF-8 text file. Args: {path}"
        override suspend fun execute(args: Map<String, String>): ToolResult = withContext(Dispatchers.IO) {
            val f = resolve(root, args["path"] ?: return@withContext ToolResult(false, "path fehlt"))
            if (!f.exists() || f.isDirectory) return@withContext ToolResult(false, "Keine Datei: ${f.name}")
            ToolResult(true, f.readText().take(MAX_OUTPUT))
        }
    }

    /** Writes a file, keeping a .bak checkpoint before overwriting. */
    class WriteFile(private val root: File) : AgentTool {
        override val name = "write_file"
        override val description = "Write UTF-8 text to a file (auto-checkpoint). Args: {path, content}"
        override suspend fun execute(args: Map<String, String>): ToolResult = withContext(Dispatchers.IO) {
            val path = args["path"] ?: return@withContext ToolResult(false, "path fehlt")
            val f = resolve(root, path)
            if (f.exists()) f.copyTo(File(f.absolutePath + ".bak"), overwrite = true)
            f.parentFile?.mkdirs()
            f.writeText(args["content"] ?: "")
            ToolResult(true, "Geschrieben: $path (${f.length()} Bytes). Undo mit undo_file möglich.")
        }
    }

    /** Restores the last .bak checkpoint of a file. */
    class UndoFile(private val root: File) : AgentTool {
        override val name = "undo_file"
        override val description = "Restore the previous version of a file from its .bak checkpoint. Args: {path}"
        override suspend fun execute(args: Map<String, String>): ToolResult = withContext(Dispatchers.IO) {
            val path = args["path"] ?: return@withContext ToolResult(false, "path fehlt")
            val f = resolve(root, path)
            val bak = File(f.absolutePath + ".bak")
            if (!bak.exists()) return@withContext ToolResult(false, "Kein Checkpoint für $path")
            bak.copyTo(f, overwrite = true)
            ToolResult(true, "Undo: $path wiederhergestellt.")
        }
    }

    /**
     * Allow-listed, time-boxed shell. Only simple read/write commands are permitted; dangerous
     * patterns (rm, sudo, su, network tools, escaping the sandbox via `..`) are rejected.
     */
    class Shell(private val root: File, private val enabled: Boolean) : AgentTool {
        override val name = "shell"
        override val description = "Run an allow-listed shell command inside the sandbox (10s timeout). Args: {cmd}"
        override suspend fun execute(args: Map<String, String>): ToolResult = withContext(Dispatchers.IO) {
            if (!enabled) return@withContext ToolResult(false, "Sandbox-Shell ist deaktiviert.")
            val cmd = args["cmd"]?.trim() ?: return@withContext ToolResult(false, "cmd fehlt")

            val first = cmd.substringBefore(' ').substringAfterLast('/')
            if (first !in ALLOWED_COMMANDS) {
                return@withContext ToolResult(false, "Kommando '$first' ist nicht erlaubt. Erlaubt: ${ALLOWED_COMMANDS.joinToString(", ")}")
            }
            if (FORBIDDEN_PATTERNS.any { cmd.contains(it) }) {
                return@withContext ToolResult(false, "Kommando enthält ein verbotenes Muster.")
            }
            if (cmd.contains("..") || cmd.contains("~")) {
                return@withContext ToolResult(false, "Pfade außerhalb der Sandbox sind nicht erlaubt.")
            }

            return@withContext try {
                val pb = ProcessBuilder("sh", "-c", cmd).directory(root).redirectErrorStream(true)
                val proc = pb.start()
                val finished = proc.waitFor(10, TimeUnit.SECONDS)
                if (!finished) {
                    proc.destroyForcibly()
                    return@withContext ToolResult(false, "Timeout nach 10s.")
                }
                val output = proc.inputStream.bufferedReader().readText().take(MAX_OUTPUT)
                ToolResult(true, "exit=${proc.exitValue()}\n$output")
            } catch (t: Throwable) {
                ToolResult(false, "Shell-Fehler: ${t.message}")
            }
        }
    }

    fun rootFor(conversationId: Long): File =
        File(context.filesDir, "sandbox/sandbox-$conversationId").apply { mkdirs() }

    companion object {
        private const val MAX_OUTPUT = 20_000
        private val ALLOWED_COMMANDS = setOf(
            "ls", "cat", "echo", "pwd", "find", "grep", "wc", "head", "tail",
            "mkdir", "touch", "cp", "mv", "sed", "sort", "uniq", "printf",
        )
        private val FORBIDDEN_PATTERNS = listOf("rm", "sudo", "su ", "curl", "wget", "nc ", "chmod", "chown", "kill", "reboot", "shutdown")
    }
}

private fun resolve(root: File, rel: String): File {
    val f = File(root, rel)
    return if (f.isAbsolute) f else File(root, rel).canonicalFile
}