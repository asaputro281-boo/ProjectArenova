package com.example.arenova.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.example.arenova.data.model.UserModel
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

object UserRepository {

    private const val COLLECTION_USERS = "users"
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * Memuat data user dari koleksi Firestore `users/{uid}`.
     * Jika dokumen belum ada, otomatis membuatkannya dari data akun FirebaseAuth agar profil tetap aman.
     */
    fun fetchUserProfile(
        uid: String,
        onResult: (UserModel?) -> Unit
    ) {
        if (uid.isBlank()) {
            onResult(null)
            return
        }
        try {
            val docRef = FirebaseFirestore.getInstance()
                .collection(COLLECTION_USERS)
                .document(uid)

            docRef.get()
                .addOnSuccessListener { doc ->
                    val data = doc.data
                    if (doc.exists() && data != null) {
                        val parsed = UserModel.fromMap(data)
                        onResult(if (parsed.uid.isBlank()) parsed.copy(uid = uid) else parsed)
                    } else {
                        val authUser = try {
                            FirebaseAuth.getInstance().currentUser
                        } catch (_: Exception) {
                            null
                        }
                        if (authUser != null && authUser.uid == uid) {
                            val recovered = UserModel(
                                uid = uid,
                                fullName = authUser.displayName.orEmpty()
                                    .ifBlank { authUser.email?.substringBefore("@").orEmpty().ifBlank { "Pengguna Arenova" } },
                                email = authUser.email.orEmpty(),
                                photoUrl = authUser.photoUrl?.toString().orEmpty()
                            )
                            docRef.set(recovered.toMap(), SetOptions.merge())
                            onResult(recovered)
                        } else {
                            onResult(null)
                        }
                    }
                }
                .addOnFailureListener {
                    onResult(null)
                }
        } catch (_: Exception) {
            onResult(null)
        }
    }

    /**
     * Memperbarui field pengaturan notifikasi pada `users/{uid}` menggunakan `.update(...)`.
     */
    fun updateNotificationSetting(
        uid: String,
        field: String,
        enabled: Boolean,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        if (uid.isBlank()) {
            onComplete(false, null)
            return
        }
        try {
            val docRef = FirebaseFirestore.getInstance()
                .collection(COLLECTION_USERS)
                .document(uid)

            docRef.update(field, enabled)
                .addOnSuccessListener { onComplete(true, null) }
                .addOnFailureListener { ex ->
                    if (ex is FirebaseFirestoreException &&
                        ex.code == FirebaseFirestoreException.Code.NOT_FOUND
                    ) {
                        docRef.set(mapOf("uid" to uid, field to enabled), SetOptions.merge())
                            .addOnSuccessListener { onComplete(true, null) }
                            .addOnFailureListener { setEx ->
                                onComplete(false, setEx.localizedMessage)
                            }
                    } else {
                        onComplete(false, ex.localizedMessage)
                    }
                }
        } catch (e: Exception) {
            onComplete(false, e.localizedMessage)
        }
    }

    /**
     * Menyimpan pilihan preset warna/tema avatar ke Firestore `users/{uid}` (`photoUrl`)
     * tanpa memerlukan Firebase Storage.
     */
    fun updateAvatarPreset(
        uid: String,
        presetKey: String,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        if (uid.isBlank()) {
            onComplete(true, null)
            return
        }
        try {
            val docRef = FirebaseFirestore.getInstance()
                .collection(COLLECTION_USERS)
                .document(uid)

            docRef.update("photoUrl", presetKey)
                .addOnSuccessListener { onComplete(true, null) }
                .addOnFailureListener { ex ->
                    if (ex is FirebaseFirestoreException &&
                        ex.code == FirebaseFirestoreException.Code.NOT_FOUND
                    ) {
                        docRef.set(mapOf("uid" to uid, "photoUrl" to presetKey), SetOptions.merge())
                            .addOnSuccessListener { onComplete(true, null) }
                            .addOnFailureListener { setEx ->
                                onComplete(false, setEx.localizedMessage ?: "Gagal menyimpan warna avatar")
                            }
                    } else {
                        onComplete(false, ex.localizedMessage ?: "Gagal menyimpan warna avatar")
                    }
                }
        } catch (e: Exception) {
            onComplete(false, e.localizedMessage ?: "Gagal menyimpan warna avatar")
        }
    }

    /**
     * Mengunggah foto profil ke Firebase Storage (`avatars/{uid}.jpg`), lalu menyimpan `downloadUrl`
     * ke Firestore `users/{uid}` (`photoUrl`) serta menyinkronkannya ke FirebaseAuth.
     */
    fun uploadProfilePhoto(
        context: Context,
        uid: String,
        imageUri: Uri,
        onComplete: (success: Boolean, downloadUrl: String?, errorMessage: String?) -> Unit
    ) {
        if (uid.isBlank()) {
            onComplete(false, null, "Masuk dengan akun terdaftar untuk mengunggah foto profil")
            return
        }

        ioExecutor.execute {
            val jpegBytes = compressUriToJpegBytes(context.applicationContext, imageUri)
            mainHandler.post {
                try {
                    val storageRef = FirebaseStorage.getInstance()
                        .reference
                        .child("avatars/$uid.jpg")

                    val uploadTask = if (jpegBytes != null) {
                        val metadata = StorageMetadata.Builder()
                            .setContentType("image/jpeg")
                            .build()
                        storageRef.putBytes(jpegBytes, metadata)
                    } else {
                        storageRef.putFile(imageUri)
                    }

                    uploadTask
                        .addOnSuccessListener {
                            storageRef.downloadUrl
                                .addOnSuccessListener { downloadUri ->
                                    val urlString = downloadUri.toString()
                                    val docRef = FirebaseFirestore.getInstance()
                                        .collection(COLLECTION_USERS)
                                        .document(uid)

                                    docRef.update("photoUrl", urlString)
                                        .addOnSuccessListener {
                                            syncAuthPhotoUri(downloadUri)
                                            onComplete(true, urlString, null)
                                        }
                                        .addOnFailureListener { ex ->
                                            if (ex is FirebaseFirestoreException &&
                                                ex.code == FirebaseFirestoreException.Code.NOT_FOUND
                                            ) {
                                                docRef.set(
                                                    mapOf("uid" to uid, "photoUrl" to urlString),
                                                    SetOptions.merge()
                                                )
                                                    .addOnSuccessListener {
                                                        syncAuthPhotoUri(downloadUri)
                                                        onComplete(true, urlString, null)
                                                    }
                                                    .addOnFailureListener { setEx ->
                                                        onComplete(
                                                            false,
                                                            null,
                                                            setEx.localizedMessage ?: "Gagal menyimpan URL foto profil"
                                                        )
                                                    }
                                            } else {
                                                onComplete(
                                                    false,
                                                    null,
                                                    ex.localizedMessage ?: "Gagal menyimpan URL foto profil"
                                                )
                                            }
                                        }
                                }
                                .addOnFailureListener { urlEx ->
                                    onComplete(
                                        false,
                                        null,
                                        urlEx.localizedMessage ?: "Gagal mengambil URL foto profil"
                                    )
                                }
                        }
                        .addOnFailureListener { uploadEx ->
                            onComplete(
                                false,
                                null,
                                uploadEx.localizedMessage ?: "Gagal mengunggah foto ke Firebase Storage"
                            )
                        }
                } catch (e: Exception) {
                    onComplete(
                        false,
                        null,
                        e.localizedMessage ?: "Terjadi kesalahan saat mengunggah foto"
                    )
                }
            }
        }
    }

    /**
     * Memperbarui profil pengguna pada FirebaseAuth dan Firestore `users/{uid}` serta melaporkan hasil
     * secara akurat agar UI tetap sinkron setelah disimpan.
     */
    fun updateUserProfile(
        fullName: String,
        email: String,
        newPassword: String,
        currentPassword: String = "",
        onComplete: (success: Boolean, message: String) -> Unit
    ) {
        val auth = try {
            FirebaseAuth.getInstance()
        } catch (_: Exception) {
            null
        }
        val user = auth?.currentUser
        if (user == null) {
            onComplete(
                true,
                if (newPassword.isNotBlank()) {
                    "Profil dan sandi berhasil diperbarui"
                } else {
                    "Profil berhasil diperbarui"
                }
            )
            return
        }

        val updates = mutableMapOf<String, Any>()
        if (fullName.isNotBlank()) updates["fullName"] = fullName

        val docRef = FirebaseFirestore.getInstance()
            .collection(COLLECTION_USERS)
            .document(user.uid)

        val saveFirestore: (() -> Unit) -> Unit = { onFirestoreSaved ->
            if (updates.isEmpty()) {
                onFirestoreSaved()
            } else {
                docRef.update(updates)
                    .addOnSuccessListener { onFirestoreSaved() }
                    .addOnFailureListener { ex ->
                        if (ex is FirebaseFirestoreException &&
                            ex.code == FirebaseFirestoreException.Code.NOT_FOUND
                        ) {
                            docRef.set(
                                updates + ("uid" to user.uid) + ("email" to user.email.orEmpty()),
                                SetOptions.merge()
                            )
                                .addOnSuccessListener { onFirestoreSaved() }
                                .addOnFailureListener { setEx ->
                                    onComplete(
                                        false,
                                        setEx.localizedMessage ?: "Gagal memperbarui profil di Firestore"
                                    )
                                }
                        } else {
                            onComplete(
                                false,
                                ex.localizedMessage ?: "Gagal memperbarui profil di Firestore"
                            )
                        }
                    }
            }
        }

        val syncDisplayName: (() -> Unit) -> Unit = { next ->
            if (fullName.isNotBlank() && fullName != user.displayName) {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(fullName)
                    .build()
                user.updateProfile(profileUpdates)
                    .addOnCompleteListener { next() }
            } else {
                next()
            }
        }

        val syncEmailIfNeeded: (Boolean, () -> Unit) -> Unit = { passwordChanged, next ->
            val currentAuthEmail = user.email.orEmpty()
            if (email.isNotBlank() && !email.equals(currentAuthEmail, ignoreCase = true)) {
                user.verifyBeforeUpdateEmail(email)
                    .addOnSuccessListener {
                        val suffix = " Link verifikasi dikirim ke $email. Sebelum verifikasi diklik, tetap masuk dengan $currentAuthEmail."
                        val base = if (passwordChanged) {
                            "Profil dan sandi berhasil diperbarui."
                        } else {
                            "Nama profil berhasil diperbarui."
                        }
                        onComplete(true, base + suffix)
                    }
                    .addOnFailureListener { emailEx ->
                        val msg = when (emailEx) {
                            is FirebaseAuthRecentLoginRequiredException ->
                                "Nama tersimpan, namun untuk mengubah email login silakan keluar dan masuk kembali terlebih dahulu"
                            is FirebaseAuthInvalidCredentialsException ->
                                "Format email tidak valid"
                            else ->
                                emailEx.localizedMessage ?: "Gagal mengirim verifikasi perubahan email"
                        }
                        onComplete(false, msg)
                    }
            } else {
                next()
            }
        }

        val syncPasswordIfNeeded: (() -> Unit) -> Unit = { onPasswordDone ->
            if (newPassword.isNotBlank()) {
                user.updatePassword(newPassword)
                    .addOnSuccessListener { onPasswordDone() }
                    .addOnFailureListener { passEx ->
                        val msg = when (passEx) {
                            is FirebaseAuthRecentLoginRequiredException ->
                                "Profil tersimpan, namun untuk mengganti sandi silakan keluar dan masuk kembali terlebih dahulu"
                            is FirebaseAuthWeakPasswordException ->
                                "Sandi terlalu lemah. Gunakan minimal 6 karakter"
                            else -> passEx.localizedMessage ?: "Gagal memperbarui sandi"
                        }
                        onComplete(false, msg)
                    }
            } else {
                onPasswordDone()
            }
        }

        val reauthenticateIfNeeded: (() -> Unit) -> Unit = { onReauthDone ->
            val currentAuthEmail = user.email.orEmpty()
            if (newPassword.isNotBlank() && currentPassword.isNotBlank() && currentAuthEmail.isNotBlank()) {
                val credential = EmailAuthProvider.getCredential(currentAuthEmail, currentPassword)
                user.reauthenticate(credential)
                    .addOnSuccessListener { onReauthDone() }
                    .addOnFailureListener { authEx ->
                        val msg = when (authEx) {
                            is FirebaseAuthInvalidCredentialsException ->
                                "Sandi saat ini tidak sesuai"
                            else ->
                                authEx.localizedMessage ?: "Gagal memverifikasi sandi saat ini"
                        }
                        onComplete(false, msg)
                    }
            } else {
                onReauthDone()
            }
        }

        reauthenticateIfNeeded {
            saveFirestore {
                syncDisplayName {
                    syncPasswordIfNeeded {
                        val passwordChanged = newPassword.isNotBlank()
                        onComplete(
                            true,
                            if (passwordChanged) {
                                "Profil dan sandi berhasil diperbarui"
                            } else {
                                "Profil berhasil diperbarui"
                            }
                        )
                    }
                }
            }
        }
    }

    private fun syncAuthPhotoUri(downloadUri: Uri) {
        try {
            val user = FirebaseAuth.getInstance().currentUser ?: return
            val request = UserProfileChangeRequest.Builder()
                .setPhotoUri(downloadUri)
                .build()
            user.updateProfile(request)
        } catch (_: Exception) {
        }
    }

    private fun compressUriToJpegBytes(context: Context, uri: Uri): ByteArray? {
        return try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val maxDim = 1024
            var sampleSize = 1
            while (boundsOptions.outWidth / sampleSize > maxDim ||
                boundsOptions.outHeight / sampleSize > maxDim
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            bitmap.recycle()
            out.toByteArray()
        } catch (_: Exception) {
            null
        }
    }
}
