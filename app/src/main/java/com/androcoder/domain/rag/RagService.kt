package com.androcoder.domain.rag

import com.androcoder.core.model.Project
import com.androcoder.data.repository.ProjectRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Baut einen lazily gecachten Term-Überlappungs-Index über ein Projekt und liefert zu einer
 * Anfrage die passendsten Datei-Snippets als Kontext-String zurück.
 */
@Singleton
class RagService @Inject constructor(
    private val simpleRag: SimpleRag,
    private val projectRepository: ProjectRepository,
) {
    private val indices = HashMap<Long, Map<String, Map<String, Int>>>()

    /**
     * Gibt formatierten Kontext (Dateipfad + Inhalt) zu den Top-k passendsten Dateien zurück,
     * oder null wenn kein Projekt / keine Dateien vorhanden oder keine Treffer.
     */
    fun contextFor(project: Project, query: String, maxFiles: Int = 200, k: Int = 4): String? {
        val rootDir = projectRepository.rootDir(project) ?: return null
        val index = indices.getOrPut(project.id) { simpleRag.index(rootDir, maxFiles) }
        val snippets = simpleRag.query(index, rootDir, query, k)
        return if (snippets.isEmpty()) null else snippets.joinToString("\n---\n") { "[${it.path}]\n${it.text}" }
    }

    fun invalidate(projectId: Long) {
        indices.remove(projectId)
    }
}