package com.example.studyhub.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RetryOnErrorTest {

    /** Nguồn: mỗi lần được collect lấy một bước trong [steps]; "!" = ném lỗi, còn lại = phát giá trị đó. */
    private fun scripted(vararg steps: List<String>): Flow<String> {
        var collection = 0
        return flow {
            val step = steps[minOf(collection++, steps.lastIndex)]
            for (item in step) {
                if (item == "!") throw IllegalStateException("lỗi giả lập")
                emit(item)
            }
        }
    }

    private fun Flow<String>.retrying(onFailure: (Throwable) -> Unit = {}) =
        retryOnError("ERR", baseDelayMs = 1, maxDelayMs = 4, onFailure = onFailure)

    @Test
    fun errorThenRecover_emitsOnErrorOnceThenNewData() = runBlocking {
        val result = scripted(listOf("!"), listOf("ok")).retrying().take(2).toList()
        assertEquals(listOf("ERR", "ok"), result)
    }

    @Test
    fun consecutiveFailures_emitOnErrorOnlyOnce() = runBlocking {
        val failures = mutableListOf<Throwable>()
        val result = scripted(listOf("!"), listOf("!"), listOf("!"), listOf("ok"))
            .retrying { failures += it }
            .take(2)
            .toList()
        assertEquals(listOf("ERR", "ok"), result)
        assertEquals(3, failures.size)
    }

    @Test
    fun failureAfterSuccess_emitsOnErrorAgain() = runBlocking {
        val result = scripted(listOf("a", "!"), listOf("b")).retrying().take(3).toList()
        assertEquals(listOf("a", "ERR", "b"), result)
    }

    @Test
    fun noFailure_passesValuesThroughWithoutOnError() = runBlocking {
        val result = scripted(listOf("a", "b")).retrying().take(2).toList()
        assertEquals(listOf("a", "b"), result)
    }

    @Test
    fun cancellation_stopsRetrying() = runBlocking {
        var subscriptions = 0
        val alwaysFails = flow<String> {
            subscriptions++
            throw IllegalStateException("lỗi giả lập")
        }
        val finished = withTimeoutOrNull(50) { alwaysFails.retrying().toList() }
        assertNull(finished)
        val seenAtCancel = subscriptions
        kotlinx.coroutines.delay(30)
        assertEquals(seenAtCancel, subscriptions)
    }
}
