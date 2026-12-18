package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CodeLanguage
import com.example.data.model.CodeSnippet
import com.example.data.model.RunMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SnippetRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to save cloud snippets.")
    }

    fun observeSnippets(userId: String): Flow<List<CodeSnippet>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/snippets"
        emitAll(
            db.collection("users").document(uid).collection("snippets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CodeSnippet::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createSnippet(
        title: String,
        language: CodeLanguage,
        code: String,
        lastOutput: String?,
        lastRunMode: RunMode,
        starred: Boolean = false,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/snippets"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Snippet title cannot be empty." }
            require(code.length <= 32000) { "Code exceeds 32,000 character limit." }

            val docRef = db.collection("users").document(uid).collection("snippets").document()
            docPath = docRef.path

            val safeOutput = lastOutput?.take(16000)
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "title" to cleanTitle,
                "language" to language.id,
                "code" to code,
                "starred" to starred,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (safeOutput != null) {
                payload["lastOutput"] = safeOutput
            }
            if (lastRunMode != RunMode.NONE) {
                payload["lastRunMode"] = lastRunMode.id
            }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSnippet(
        snippetId: String,
        title: String,
        language: CodeLanguage,
        code: String,
        lastOutput: String?,
        lastRunMode: RunMode,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/snippets/$snippetId"
        return try {
            val uid = requireUserId()
            require(snippetId.isNotBlank()) { "Snippet ID cannot be blank." }
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Snippet title cannot be empty." }
            require(code.length <= 32000) { "Code exceeds 32,000 character limit." }

            val docRef = db.collection("users").document(uid).collection("snippets").document(snippetId)
            docPath = docRef.path

            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "language" to language.id,
                "code" to code,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (lastOutput != null) {
                updates["lastOutput"] = lastOutput.take(16000)
            }
            if (lastRunMode != RunMode.NONE) {
                updates["lastRunMode"] = lastRunMode.id
            }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleStar(snippetId: String, starred: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/snippets/$snippetId"
        return try {
            val uid = requireUserId()
            require(snippetId.isNotBlank()) { "Snippet ID cannot be blank." }
            val docRef = db.collection("users").document(uid).collection("snippets").document(snippetId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "starred" to starred,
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

    suspend fun deleteSnippet(snippetId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/snippets/$snippetId"
        return try {
            val uid = requireUserId()
            require(snippetId.isNotBlank()) { "Snippet ID cannot be blank." }
            val docRef = db.collection("users").document(uid).collection("snippets").document(snippetId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
