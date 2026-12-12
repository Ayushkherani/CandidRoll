package com.candidroll.app.camera.burst

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Single-worker Dispatchers.Default coroutine queue for asynchronous darkroom
 * frame alignment, bit-shifted IntArray merging, 3D LUT grading, and JPEG encoding.
 */
class DarkroomProcessingQueue {

    private sealed interface QueueCommand {
        data class ProcessJob(val task: suspend () -> Unit) : QueueCommand
        data class Barrier(val signal: CompletableDeferred<Unit>) : QueueCommand
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val channel = Channel<QueueCommand>(capacity = Channel.UNLIMITED)

    private val _pendingCount = MutableStateFlow(0)
    val pendingCount: StateFlow<Int> = _pendingCount.asStateFlow()

    init {
        scope.launch {
            for (cmd in channel) {
                when (cmd) {
                    is QueueCommand.ProcessJob -> {
                        try {
                            cmd.task()
                        } catch (_: Exception) {
                        } finally {
                            _pendingCount.update { (it - 1).coerceAtLeast(0) }
                        }
                    }

                    is QueueCommand.Barrier -> {
                        cmd.signal.complete(Unit)
                    }
                }
            }
        }
    }

    fun enqueue(task: suspend () -> Unit) {
        _pendingCount.update { it + 1 }
        channel.trySend(QueueCommand.ProcessJob(task))
    }

    suspend fun awaitIdle() {
        val signal = CompletableDeferred<Unit>()
        channel.send(QueueCommand.Barrier(signal))
        signal.await()
    }
}
