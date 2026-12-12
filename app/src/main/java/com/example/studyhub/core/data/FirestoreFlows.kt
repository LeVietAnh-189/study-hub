package com.example.studyhub.core.data

import android.util.Log
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch

private const val TAG = "FirestoreFlows"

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
 * Snapshot listener → Flow. Lỗi (vd thiếu quyền) được log và thay bằng [onError],
 * để không làm crash coroutine của ViewModel đang collect.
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
    }.catch { e ->
        Log.w(TAG, "Lỗi đọc Firestore", e)
        emit(onError)
    }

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
    }.catch { e ->
        Log.w(TAG, "Lỗi đọc Firestore", e)
        emit(onError)
    }
