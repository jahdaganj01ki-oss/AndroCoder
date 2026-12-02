package com.androcoder.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.androcoder.core.model.Project
import com.androcoder.data.db.Mappers.toDomain
import com.androcoder.data.db.Mappers.toEntity
import com.androcoder.data.db.ProjectDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import java.io.File
import java.net.URI

@Singleton
class ProjectRepository @Inject constructor(
    private val dao: ProjectDao,
    @ApplicationContext private val context: Context,
) {
    fun observeAll(): Flow<List<Project>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getById(id: Long): Project? = dao.getById(id)?.toDomain()

    suspend fun add(name: String, rootUri: String): Long =
        dao.insert(Project(name = name, rootUri = rootUri).toEntity())

    suspend fun delete(id: Long) = dao.delete(id)

    /** Reads a text file from a content:// URI (e.g. a document picked via SAF). */
    fun readText(uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader().readText()
        }
    }.getOrNull()

    fun queryName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    /** Liest ein Bild aus einer content://-URI und gibt es als reines Base64 zurück. */
    fun readImageBase64(uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            android.util.Base64.encodeToString(input.readBytes(), android.util.Base64.NO_WRAP)
        }
    }.getOrNull()

    /**
     * Löst den Projekt-Stammpfad auf. Funktioniert zuverlässig für file://-URIs (z. B. aus einem
     * Datei-Picker mit persistierter Berechtigung oder einem internen Verzeichnis). content://-URIs
     * können nicht direkt als File aufgelöst werden (SAF-Limitierung); dann wird null zurückgegeben.
     */
    fun rootDir(project: Project): File? = runCatching {
        File(URI(project.rootUri))
    }.getOrNull()?.takeIf { it.isDirectory }
}