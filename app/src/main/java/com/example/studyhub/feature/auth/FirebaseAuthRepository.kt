package com.example.studyhub.feature.auth

import android.util.Log
import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.NoCredentialException
import androidx.credentials.exceptions.GetCredentialException
import com.example.studyhub.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.GoogleAuthProvider
import com.example.studyhub.core.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Auth thật: Firebase Auth (email/password) giữ danh tính + phiên bền vững qua restart;
 * hồ sơ lưu Firestore `users/{uid}` (quyền ghi chỉ chủ sở hữu — xem firestore.rules).
 */
class FirebaseAuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : AuthRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _currentUser = MutableStateFlow<User?>(null)
    override val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    init {
        // Firebase SDK tự khôi phục phiên khi mở lại app → listener bắn ngay lúc khởi động.
        auth.addAuthStateListener { firebaseAuth ->
            val firebaseUser = firebaseAuth.currentUser
            if (firebaseUser == null) {
                _currentUser.value = null
            } else if (_currentUser.value?.id != firebaseUser.uid) {
                // Chỉ khôi phục phiên khi uid đổi; login/register tự set state sau khi ghi hồ sơ.
                scope.launch {
                    val profile = loadProfile(firebaseUser)
                    if (_currentUser.value?.id != firebaseUser.uid) {
                        _currentUser.value = profile
                    }
                }
            }
        }
    }

    private suspend fun loadProfile(firebaseUser: FirebaseUser): User {
        val snapshot = firestore.collection(COL_USERS).document(firebaseUser.uid).get().await()
        return snapshot.toObject(User::class.java)?.copy(id = firebaseUser.uid)
            ?: User(
                id = firebaseUser.uid,
                displayName = firebaseUser.displayName.orEmpty(),
                email = firebaseUser.email.orEmpty(),
                createdAt = System.currentTimeMillis(),
            )
    }

    override suspend fun login(email: String, password: String): Result<User> = try {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        val profile = loadProfile(result.user!!)
        _currentUser.value = profile
        Result.success(profile)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalArgumentException(authMessage(e)))
    }

    override suspend fun register(
        displayName: String,
        email: String,
        password: String,
    ): Result<User> = try {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val firebaseUser = result.user!!
        firebaseUser.updateProfile(
            UserProfileChangeRequest.Builder().setDisplayName(displayName).build()
        ).await()
        val user = User(
            id = firebaseUser.uid,
            displayName = displayName,
            email = email,
            createdAt = System.currentTimeMillis(),
        )
        firestore.collection(COL_USERS).document(user.id).set(user).await()
        _currentUser.value = user
        Result.success(user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalArgumentException(authMessage(e)))
    }

    override suspend fun logout() {
        auth.signOut()
    }

    override suspend fun updateProfile(displayName: String, bio: String): Result<User> = try {
        val firebaseUser = auth.currentUser ?: error("Chưa đăng nhập")
        firestore.collection(COL_USERS).document(firebaseUser.uid)
            .update(mapOf("displayName" to displayName, "bio" to bio))
            .await()
        Result.success(loadProfile(firebaseUser).copy(displayName = displayName, bio = bio))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalArgumentException(authMessage(e)))
    }

    override suspend fun getUser(id: String): User? {
        val snapshot = firestore.collection(COL_USERS).document(id).get().await()
        return snapshot.toObject(User::class.java)?.copy(id = id)
    }

    override suspend fun loginWithGoogle(activity: Activity): Result<User> = try {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
            return Result.failure(
                IllegalStateException("Chưa cấu hình GOOGLE_WEB_CLIENT_ID trong .env.")
            )
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .setFilterByAuthorizedAccounts(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        val credentialManager = CredentialManager.create(activity)
        val result = try {
            credentialManager.getCredential(activity, request)
        } catch (e: NoCredentialException) {
            // Một số bản Play services hủy luồng auto-select; flow nút bấm luôn hiện UI đầy đủ.
            val signInRequest = GetCredentialRequest.Builder()
                .addCredentialOption(
                    GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build()
                )
                .build()
            credentialManager.getCredential(activity, signInRequest)
        }
        val credential = result.credential
        if (credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return Result.failure(IllegalStateException("Không nhận được Google ID token."))
        }
        val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val authResult = auth.signInWithCredential(
            GoogleAuthProvider.getCredential(idToken, null)
        ).await()
        val firebaseUser = authResult.user!!
        val snapshot = firestore.collection(COL_USERS).document(firebaseUser.uid).get().await()
        val user = snapshot.toObject(User::class.java)?.copy(id = firebaseUser.uid)
            ?: User(
                id = firebaseUser.uid,
                displayName = firebaseUser.displayName.orEmpty(),
                email = firebaseUser.email.orEmpty(),
                avatarUrl = firebaseUser.photoUrl?.toString().orEmpty(),
                createdAt = System.currentTimeMillis(),
            ).also { firestore.collection(COL_USERS).document(it.id).set(it).await() }
        _currentUser.value = user
        Result.success(user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialException) {
        Log.e("StudyHubGoogle", "GetCredentialException type=${e.type}", e)
        Result.failure(
            IllegalArgumentException(
                when {
                    e.message?.contains("UNREGISTERED_ON_API_CONSOLE", ignoreCase = true) == true ->
                        "Chưa đăng ký Android OAuth client (package + SHA-1) trên Google Cloud Console. Xem README mục Đăng nhập Google."
                    e.message?.contains("reauth", ignoreCase = true) == true ->
                        "Tài khoản Google trên máy cần đăng nhập lại. Mở Gmail hoặc Cài đặt → Tài khoản để xác thực lại rồi thử lại."
                    else ->
                        "Đăng nhập Google bị hủy hoặc không khả dụng trên thiết bị."
                }
            )
        )
    } catch (e: Exception) {
        Log.e("StudyHubGoogle", "Google sign-in failed", e)
        Result.failure(IllegalArgumentException(authMessage(e)))
    }

    /** Mã lỗi Firebase → thông báo tiếng Việt nói rõ việc cần làm. */
    private fun authMessage(e: Exception): String = when {
        e is FirebaseAuthException && e.errorCode == "CONFIGURATION_NOT_FOUND" ->
            "Email/Password chưa bật trên Firebase Console (Authentication → Sign-in method)."
        e is FirebaseAuthException && e.errorCode == "ERROR_INVALID_EMAIL" ->
            "Email không hợp lệ."
        e is FirebaseAuthException && e.errorCode == "ERROR_EMAIL_ALREADY_IN_USE" ->
            "Email này đã được đăng ký."
        e is FirebaseAuthException && e.errorCode == "ERROR_WEAK_PASSWORD" ->
            "Mật khẩu quá yếu (tối thiểu 6 ký tự)."
        e is FirebaseAuthException && e.errorCode == "ERROR_USER_NOT_FOUND" ->
            "Tài khoản không tồn tại."
        e is FirebaseAuthException &&
            (e.errorCode == "ERROR_WRONG_PASSWORD" || e.errorCode == "ERROR_INVALID_CREDENTIAL") ->
            "Email hoặc mật khẩu không đúng."
        else -> e.message ?: "Lỗi không xác định."
    }

    private companion object {
        const val COL_USERS = "users"
    }
}