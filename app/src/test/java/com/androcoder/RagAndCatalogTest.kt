package com.androcoder

import com.androcoder.domain.provider.ProviderModelCatalog
import com.androcoder.domain.rag.SimpleRag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class RagAndCatalogTest {

    @Test
    fun `rag finds file by term overlap`() {
        val root = Files.createTempDirectory("androcoder-rag").toFile()
        File(root, "Main.kt").writeText("fun main() { println(\"login handler\") }")
        File(root, "README.md").writeText("# Project\nNothing relevant here.")

        val rag = SimpleRag()
        val index = rag.index(root)
        val snippets = rag.query(index, root, "login handler", k = 2)

        assertTrue(snippets.isNotEmpty())
        assertEquals("Main.kt", snippets.first().path)
    }

    @Test
    fun `model catalog has defaults for every provider`() {
        val catalog = ProviderModelCatalog()
        listOf(
            "openai", "anthropic", "gemini", "deepseek",
            "openrouter", "nvidia_nim", "kilo_gateway", "self_hosted",
        ).forEach { providerId ->
            assertTrue("Keine Modelle für $providerId", catalog.modelsFor(providerId).isNotEmpty())
            assertTrue("Kein Default-Modell für $providerId", catalog.defaultFor(providerId).isNotBlank())
        }
    }
}

private fun File(parent: java.io.File, name: String): java.io.File = java.io.File(parent, name).apply { createNewFile() }