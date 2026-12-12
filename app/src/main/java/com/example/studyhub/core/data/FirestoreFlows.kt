package com.example.studyhub.core.data

import android.util.Log
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen

private const val TAG = "FirestoreFlows"

/** Chờ 2s sau lỗi đầu tiên, gấp đôi mỗi lần lỗi liên tiếp, tối đa 60s. */
internal const val RETRY_BASE_DELAY_MS = 2_000L
internal const val RETRY_MAX_DELAY_MS = 60_000L

/** runCatching nhưng không nuốt CancellationException (dùng trong repository có suspend). */
inline fun <T> attempt(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

/**
 * Snapshot listener → Flow. Khi listener lỗi (vd thiếu quyền, rules chưa deploy) thì phát [onError]
 * một lần cho cả chuỗi lỗi liên tiếp rồi đăng ký lại sau một khoảng chờ tăng dần, nên luồng tự hồi phục
 * khi nguyên nhân hết (rules được sửa, đăng nhập lại...) và không làm crash coroutine của ViewModel.
 */
fun <T> Query.snapshotFlow(onError: T, map: (QuerySnapshot) -> T): Flow<T> =
    callbackFlow {
        val registration = addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else if (snapshot != null) {
                trySend(map(snapshot))
            }
        }
        awaitClose { registration.remove() }
    }.retryOnError(onError) { Log.w(TAG, "Lỗi đọc Firestore, sẽ thử lại", it) }

/** Như [snapshotFlow] nhưng cho một document. */
fun <T> DocumentReference.snapshotFlow(onError: T, map: (DocumentSnapshot) -> T): Flow<T> =
    callbackFlow {
        val registration = addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else if (snapshot != null) {
                trySend(map(snapshot))
            }
        }
        awaitClose { registration.remove() }
    }.retryOnError(onError) { Log.w(TAG, "Lỗi đọc Firestore, sẽ thử lại", it) }

/**
 * Đăng ký lại luồng nguồn mỗi khi nó lỗi, chờ [baseDelayMs] nhân đôi theo số lần lỗi liên tiếp (tối đa [maxDelayMs]).
 * Phát [onError] ở lần lỗi đầu của mỗi chuỗi lỗi liên tiếp; một giá trị thành công đặt lại chuỗi.
 * Huỷ coroutine thì dừng hẳn (không thử lại).
 */
internal fun <T> Flow<T>.retryOnError(
    onError: T,
    baseDelayMs: Long = RETRY_BASE_DELAY_MS,
    maxDelayMs: Long = RETRY_MAX_DELAY_MS,
    onFailure: (Throwable) -> Unit = {},
): Flow<T> = flow {
    var consecutiveFailures = 0
    emitAll(
        this@retryOnError
            .onEach { consecutiveFailures = 0 }
            .retryWhen { cause, _ ->
                onFailure(cause)
                if (consecutiveFailures == 0) emit(onError)
                delay(minOf(baseDelayMs shl minOf(consecutiveFailures, MAX_BACKOFF_SHIFT), maxDelayMs))
                consecutiveFailures++
                true
            },
    )
}

private const val MAX_BACKOFF_SHIFT = 5
