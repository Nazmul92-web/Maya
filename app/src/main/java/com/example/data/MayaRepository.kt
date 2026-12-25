package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MayaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারীকে আগে Google দিয়ে সাইন-ইন করতে হবে।")
    }

    private fun userDocRef(uid: String) = db.collection("users").document(uid)
    private fun memoriesRef(uid: String) = userDocRef(uid).collection("memories")
    private fun messagesRef(uid: String) = userDocRef(uid).collection("messages")

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDocRef(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMemories(userId: String): Flow<List<MemoryItem>> = flow {
        val path = "users/$userId/memories"
        emitAll(
            memoriesRef(userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MemoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(userId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/messages"
        emitAll(
            messagesRef(userId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureDefaultProfile(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val ref = userDocRef(userId)
            val existing = ref.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "companionName" to "মায়া",
                    "userNickname" to "",
                    "preferredLanguage" to LanguageMode.BENGALI.code,
                    "warmthLevel" to WarmthLevel.AFFECTIONATE.code,
                    "customPromptNote" to "",
                    "currentMood" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProfile(
        userId: String,
        companionName: String,
        userNickname: String,
        preferredLanguage: LanguageMode,
        warmthLevel: WarmthLevel,
        customPromptNote: String,
        currentMood: String,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanName = companionName.trim().ifBlank { "মায়া" }
                .take(MayaValidation.MAX_COMPANION_NAME)
            val cleanNickname = userNickname.trim().take(MayaValidation.MAX_NICKNAME)
            val cleanNote = customPromptNote.trim().take(MayaValidation.MAX_CUSTOM_NOTE)
            val cleanMood = currentMood.trim().take(MayaValidation.MAX_MOOD_LEN)

            val ref = userDocRef(userId)
            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "companionName" to cleanName,
                        "userNickname" to cleanNickname,
                        "preferredLanguage" to preferredLanguage.code,
                        "warmthLevel" to warmthLevel.code,
                        "customPromptNote" to cleanNote,
                        "currentMood" to cleanMood,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "companionName" to cleanName,
                        "userNickname" to cleanNickname,
                        "preferredLanguage" to preferredLanguage.code,
                        "warmthLevel" to warmthLevel.code,
                        "customPromptNote" to cleanNote,
                        "currentMood" to cleanMood,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMood(userId: String, moodKey: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanMood = moodKey.trim().take(MayaValidation.MAX_MOOD_LEN)
            val ref = userDocRef(userId)
            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "companionName" to "মায়া",
                        "userNickname" to "",
                        "preferredLanguage" to LanguageMode.BENGALI.code,
                        "warmthLevel" to WarmthLevel.AFFECTIONATE.code,
                        "customPromptNote" to "",
                        "currentMood" to cleanMood,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "currentMood" to cleanMood,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMemory(
        userId: String,
        category: MemoryCategory,
        content: String,
    ): Result<Unit> {
        var docPath = "users/$userId/memories"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanContent = content.trim()
            require(cleanContent.isNotEmpty()) { "স্মৃতির বিবরণ খালি রাখা যাবে না।" }
            val boundedContent = cleanContent.take(MayaValidation.MAX_MEMORY_CONTENT)
            val docRef = memoriesRef(userId).document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "category" to category.code,
                    "content" to boundedContent,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMemory(
        userId: String,
        memoryId: String,
        category: MemoryCategory,
        content: String,
    ): Result<Unit> {
        val docPath = "users/$userId/memories/$memoryId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(memoryId.isNotBlank()) { "Memory ID must not be blank" }
            val cleanContent = content.trim()
            require(cleanContent.isNotEmpty()) { "স্মৃতির বিবরণ খালি রাখা যাবে না।" }
            memoriesRef(userId).document(memoryId).update(
                mapOf(
                    "category" to category.code,
                    "content" to cleanContent.take(MayaValidation.MAX_MEMORY_CONTENT),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(userId: String, memoryId: String): Result<Unit> {
        val docPath = "users/$userId/memories/$memoryId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(memoryId.isNotBlank()) { "Memory ID must not be blank" }
            memoriesRef(userId).document(memoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMessage(
        userId: String,
        role: String,
        text: String,
        moodTag: String? = null,
    ): Result<String> {
        var docPath = "users/$userId/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(role == "user" || role == "model") { "Invalid role: $role" }
            val cleanText = text.trim()
            require(cleanText.isNotEmpty()) { "Message text must not be blank" }
            val docRef = messagesRef(userId).document()
            docPath = docRef.path

            val rawMap = mutableMapOf<String, Any?>(
                "role" to role,
                "text" to cleanText.take(MayaValidation.MAX_MESSAGE_LENGTH),
                "moodTag" to moodTag?.trim()?.take(MayaValidation.MAX_MOOD_LEN)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
            )
            @Suppress("UNCHECKED_CAST")
            val filtered = rawMap.filterValues { it != null } as Map<String, Any>
            docRef.set(filtered).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllMessages(userId: String): Result<Unit> {
        val path = "users/$userId/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val snapshot = messagesRef(userId).get().await()
            val chunks = snapshot.documents.chunked(400)
            for (chunk in chunks) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

fun formatTimestampShort(ts: Timestamp?): String {
    if (ts == null) return ""
    val date = ts.toDate()
    val fmt = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
    return fmt.format(date)
}
