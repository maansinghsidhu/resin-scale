package com.northfield.resinscale.data.remote

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.northfield.resinscale.BuildConfig
import com.northfield.resinscale.data.local.PreferencesRepository
import com.northfield.resinscale.data.local.ResinDatabase
import com.northfield.resinscale.data.local.ResinPourEntity
import com.northfield.resinscale.domain.model.MoldGeometry
import com.northfield.resinscale.domain.model.SavedPourRecord
import com.northfield.resinscale.domain.model.SlabPhotoEstimate
import com.northfield.resinscale.domain.model.SyncState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CloudSyncRepository(
    context: Context,
    private val database: ResinDatabase,
    private val prefsRepo: PreferencesRepository,
) {
    private val appContext = context.applicationContext
    private val _syncState = MutableStateFlow(SyncState())
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    fun refreshState() {
        val firebaseReady = isFirebaseAvailable()
        val auth = if (firebaseReady) tenantAuth() else null
        val user = auth?.currentUser
        _syncState.update {
            it.copy(
                isCloudConfigured = firebaseReady,
                isSignedIn = user != null,
                userEmail = user?.email,
                userUid = user?.uid,
            )
        }
    }

    suspend fun signInWithGoogle(activity: Activity): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isFirebaseAvailable()) {
            _syncState.update {
                it.copy(statusMessage = "Firebase config unavailable in this build. Local mode active.")
            }
            return@withContext Result.failure(IllegalStateException("Firebase not initialized"))
        }

        val webClientIdRes = appContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appContext.packageName,
        )
        if (webClientIdRes == 0) {
            _syncState.update {
                it.copy(statusMessage = "Google OAuth web client ID not provisioned yet.")
            }
            return@withContext Result.failure(IllegalStateException("Missing default_web_client_id"))
        }

        return@withContext runCatching {
            val webClientId = appContext.getString(webClientIdRes)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(activity)
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
                val user = authResult.user
                _syncState.update {
                    it.copy(
                        isSignedIn = user != null,
                        userEmail = user?.email,
                        userUid = user?.uid,
                        statusMessage = "Signed in to ResinScale cloud tenant",
                    )
                }
            } else {
                error("Unexpected credential type")
            }
        }.onFailure { err ->
            _syncState.update { it.copy(statusMessage = err.localizedMessage ?: "Sign-in unavailable") }
        }
    }

    suspend fun signOut() {
        withContext(Dispatchers.IO) {
            if (isFirebaseAvailable()) {
                runCatching { tenantAuth().signOut() }
                runCatching {
                    CredentialManager.create(appContext)
                        .clearCredentialState(ClearCredentialStateRequest())
                }
            }
            _syncState.update {
                it.copy(
                    isSignedIn = false,
                    userEmail = null,
                    userUid = null,
                    statusMessage = "Signed out — offline vault preserved",
                )
            }
        }
    }

    suspend fun syncNow(): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isFirebaseAvailable()) {
            _syncState.update { it.copy(statusMessage = "Offline / Local Preview Active") }
            return@withContext Result.failure(IllegalStateException("Firebase not initialized"))
        }
        val user = tenantAuth().currentUser
        if (user == null) {
            _syncState.update { it.copy(statusMessage = "Sign in with Google to sync to cloud") }
            return@withContext Result.failure(IllegalStateException("Not signed in"))
        }

        _syncState.update { it.copy(isSyncing = true, statusMessage = null) }
        return@withContext runCatching {
            val db = namedFirestore()
            val uid = user.uid
            val localPours = database.pourDao().getAll().map { it.toDomain() }
            pushLocalPours(db, uid, localPours)
            val remoteRecords = pullRemotePours(db, uid)
            if (remoteRecords.isNotEmpty()) {
                database.pourDao().upsertAll(remoteRecords.map(ResinPourEntity::fromDomain))
            }
            pushPreferences(db, uid)

            val now = System.currentTimeMillis()
            prefsRepo.setLastSyncedEpochMs(now)
            val label = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(now))
            _syncState.update {
                it.copy(
                    isSyncing = false,
                    lastSyncedLabel = label,
                    statusMessage = "Synced ${remoteRecords.size.coerceAtLeast(localPours.size)} records",
                )
            }
        }.onFailure { err ->
            _syncState.update {
                it.copy(
                    isSyncing = false,
                    statusMessage = err.localizedMessage ?: "Cloud sync failed",
                )
            }
        }
    }

    private suspend fun pushLocalPours(
        db: FirebaseFirestore,
        uid: String,
        pours: List<SavedPourRecord>,
    ) {
        pours.forEach { pour ->
            val payload = mapOf(
                "id" to pour.id,
                "title" to pour.title,
                "geometry" to pour.geometry.name,
                "resinSystemId" to pour.resinSystemId,
                "resinSystemName" to pour.resinSystemName,
                "totalVolumeCm3" to pour.totalVolumeCm3,
                "totalGrams" to pour.totalGrams,
                "partAGrams" to pour.partAGrams,
                "partBGrams" to pour.partBGrams,
                "layerCount" to pour.layerCount,
                "depthMm" to pour.depthMm,
                "wasteMarginPct" to pour.wasteMarginPct,
                "totalCostUsd" to pour.totalCostUsd,
                "createdAtEpochMs" to pour.createdAtEpochMs,
                "notes" to pour.notes,
            )
            db.collection("users").document(uid)
                .collection("records").document("resin_pours")
                .collection("items").document(pour.id)
                .set(payload, SetOptions.merge())
                .await()
        }
    }

    private suspend fun pullRemotePours(db: FirebaseFirestore, uid: String): List<SavedPourRecord> {
        val snapshot = db.collection("users").document(uid)
            .collection("records").document("resin_pours")
            .collection("items")
            .get()
            .await()
        return snapshot.documents.mapNotNull(::docToPourRecord)
    }

    private fun docToPourRecord(doc: DocumentSnapshot): SavedPourRecord? {
        val title = doc.getString("title") ?: return null
        val geometry = runCatching {
            MoldGeometry.valueOf(doc.getString("geometry") ?: "RIVER_CHANNEL")
        }.getOrDefault(MoldGeometry.RIVER_CHANNEL)

        return SavedPourRecord(
            id = doc.id,
            title = title,
            geometry = geometry,
            resinSystemId = doc.getString("resinSystemId") ?: "sys_deep_pour_2_1",
            resinSystemName = doc.getString("resinSystemName") ?: "Deep Pour River 2:1",
            totalVolumeCm3 = doc.getDouble("totalVolumeCm3") ?: 0.0,
            totalGrams = doc.getDouble("totalGrams") ?: 0.0,
            partAGrams = doc.getDouble("partAGrams") ?: 0.0,
            partBGrams = doc.getDouble("partBGrams") ?: 0.0,
            layerCount = (doc.getLong("layerCount") ?: 1L).toInt(),
            depthMm = doc.getDouble("depthMm") ?: 0.0,
            wasteMarginPct = doc.getDouble("wasteMarginPct") ?: 8.0,
            totalCostUsd = doc.getDouble("totalCostUsd") ?: 0.0,
            createdAtEpochMs = doc.getLong("createdAtEpochMs") ?: System.currentTimeMillis(),
            notes = doc.getString("notes") ?: "",
        )
    }

    private suspend fun pushPreferences(db: FirebaseFirestore, uid: String) {
        val prefs = prefsRepo.getSnapshot()
        db.collection("users").document(uid)
            .collection("preferences").document("studio")
            .set(
                mapOf(
                    "themeMode" to prefs.themeMode.name,
                    "defaultUnitSystem" to prefs.defaultUnitSystem.name,
                    "defaultWastePct" to prefs.defaultWastePct,
                ),
                SetOptions.merge(),
            )
            .await()
    }

    suspend fun saveAiEstimateHistory(estimate: SlabPhotoEstimate) {
        if (!isFirebaseAvailable()) return
        val user = tenantAuth().currentUser ?: return
        runCatching {
            namedFirestore().collection("users").document(user.uid)
                .collection("ai_history").document("est_${System.currentTimeMillis()}")
                .set(
                    mapOf(
                        "voidAreaPercent" to estimate.voidAreaPercent,
                        "estimatedLengthInches" to estimate.estimatedLengthInches,
                        "estimatedDepthInches" to estimate.estimatedDepthInches,
                        "recommendedLayers" to estimate.recommendedLayers,
                        "summaryNote" to estimate.summaryNote,
                        "createdAtEpochMs" to System.currentTimeMillis(),
                    ),
                )
        }
    }

    private fun isFirebaseAvailable(): Boolean =
        runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)

    private fun tenantAuth(): FirebaseAuth =
        FirebaseAuth.getInstance().apply { setTenantId(BuildConfig.FIREBASE_TENANT_ID) }

    private fun namedFirestore(): FirebaseFirestore =
        FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)
}
