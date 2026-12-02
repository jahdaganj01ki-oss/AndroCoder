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

@Singleton
class ProjectRepository @Inject constructor(
    private val dao: ProjectDao,
    @ApplicationContext private val context: Context,
) {
    fun observeAll(): Flow<List<Project>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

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
}