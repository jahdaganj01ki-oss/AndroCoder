package com.androcoder.domain.rag

import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Minimal, dependency-free retrieval over a project's text files. Scores files by term overlap
 * with the query (a simple TF vector) and returns the top-k snippets. Good enough to ground a
 * coding assistant without a heavyweight vector DB.
 */
@Singleton
class SimpleRag @Inject constructor() {

    data class Snippet(val path: String, val score: Double, val text: String)

    private val token = Regex("[A-Za-z_][A-Za-z0-9_]{2,}")

    fun index(root: File, maxFiles: Int = 400): Map<String, Map<String, Int>> {
        val index = HashMap<String, Map<String, Int>>()
        val files = root.walkTopDown()
            .filter { it.isFile && it.length() < 512_000 }
            .take(maxFiles)
        for (f in files) {
            val text = runCatching { f.readText() }.getOrNull() ?: continue
            val counts = HashMap<String, Int>()
            token.findAll(text).forEach { counts[it.value] = (counts[it.value] ?: 0) + 1 }
            index[f.relativeTo(root).path] = counts
        }
        return index
    }

    fun query(index: Map<String, Map<String, Int>>, root: File, q: String, k: Int = 4): List<Snippet> {
        val qTerms = token.findAll(q).map { it.value }.toSet()
        if (qTerms.isEmpty()) return emptyList()
        return index.entries
            .map { (path, counts) ->
                val score = qTerms.sumOf { counts[it] ?: 0 }.toDouble()
                path to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(k)
            .mapNotNull { (path, score) ->
                val text = runCatching { File(root, path).readText().take(4000) }.getOrNull() ?: return@mapNotNull null
                Snippet(path, score, text)
            }
    }
}