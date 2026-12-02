package com.androcoder.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ProjectFile(
    val path: String,
    val size: Long,
    val isDirectory: Boolean = false,
)

@Serializable
data class Project(
    val id: Long = 0,
    val name: String,
    val rootUri: String,
    val createdAt: Long = System.currentTimeMillis(),
)