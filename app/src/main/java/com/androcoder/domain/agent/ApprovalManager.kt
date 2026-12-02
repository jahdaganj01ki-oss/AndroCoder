package com.androcoder.domain.agent

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Vermittelt zwischen Agent-Engine und UI: Die Engine fordert eine Bestätigung an und wartet,
 * bis die UI sie per approve()/reject() auflöst. So werden dateiändernde Schritte einzeln
 * freigegeben (Human-in-the-loop).
 */
@Singleton
class ApprovalManager @Inject constructor() {

    data class Request(
        val id: String = UUID.randomUUID().toString(),
        val tool: String,
        val path: String,
        val oldContent: String,
        val newContent: String,
    )

    data class Result(val id: String, val approved: Boolean)

    private val _requests = MutableSharedFlow<Request>(extraBufferCapacity = 8)
    val requests: SharedFlow<Request> = _requests.asSharedFlow()

    private val _results = MutableSharedFlow<Result>(extraBufferCapacity = 8)
    private val results: SharedFlow<Result> = _results.asSharedFlow()

    /** Sendet eine Anfrage an die UI und wartet auf die Entscheidung. */
    suspend fun requestAndWait(request: Request): Boolean {
        _requests.emit(request)
        return results.first { it.id == request.id }.approved
    }

    fun resolve(result: Result) {
        _results.tryEmit(result)
    }
}