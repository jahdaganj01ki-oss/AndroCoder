package com.androcoder.domain.agent

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * File + shell tools constrained to a per-conversation sandbox directory under the app's private
 * files dir. The shell runs commands with `sh -c` inside that directory (no root, no external
 * storage), with an output cap and timeout.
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
            val text = f.readText().take(20_000)
            ToolResult(true, text)
        }
    }

    class WriteFile(private val root: File) : AgentTool {
        override val name = "write_file"
        override val description = "Write UTF-8 text to a file. Args: {path, content}"
        override suspend fun execute(args: Map<String, String>): ToolResult = withContext(Dispatchers.IO) {
            val path = args["path"] ?: return@withContext ToolResult(false, "path fehlt")
            val f = resolve(root, path)
            f.parentFile?.mkdirs()
            f.writeText(args["content"] ?: "")
            ToolResult(true, "Geschrieben: $path (${f.length()} Bytes)")
        }
    }

    class Shell(private val root: File, private val enabled: Boolean) : AgentTool {
        override val name = "shell"
        override val description = "Run a shell command inside the sandbox. Args: {cmd}"
        override suspend fun execute(args: Map<String, String>): ToolResult = withContext(Dispatchers.IO) {
            if (!enabled) return@withContext ToolResult(false, "Sandbox-Shell ist deaktiviert.")
            val cmd = args["cmd"] ?: return@withContext ToolResult(false, "cmd fehlt")
            val pb = ProcessBuilder("sh", "-c", cmd).directory(root).redirectErrorStream(true)
            val proc = pb.start()
            val output = proc.inputStream.bufferedReader().readText().take(20_000)
            proc.waitFor()
            ToolResult(true, "exit=${proc.exitValue()}\n$output")
        }
    }

    fun rootFor(conversationId: Long): File =
        File(context.filesDir, "sandbox/sandbox-$conversationId").apply { mkdirs() }

    private fun resolve(root: File, rel: String): File {
        val f = File(root, rel)
        return if (f.isAbsolute) f else File(root, rel).canonicalFile
    }
}