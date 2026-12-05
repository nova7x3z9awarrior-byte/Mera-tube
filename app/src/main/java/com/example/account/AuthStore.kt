package com.example.account

import android.content.Context
import com.example.core.AppLog
import com.example.diagnostics.DiagnosticEvent
import com.example.diagnostics.DiagnosticRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class AccountRecord(
    val id: String,
    val name: String,
    val email: String? = null,
    val photoUrl: String? = null,
    val pageId: String? = null,
    val encryptedAccessToken: String,
    val encryptedRefreshToken: String,
    val expiresAtMs: Long,
    val clientId: String,
    val clientSecret: String
)

@Serializable
data class AuthSnapshot(
    val activeAccountId: String? = null,
    val accounts: List<AccountRecord> = emptyList(),
    val encryptedClientId: String? = null,
    val encryptedClientSecret: String? = null
)

data class AuthAccountUi(
    val id: String,
    val name: String,
    val email: String?,
    val photoUrl: String?,
    val pageId: String?,
    val isActive: Boolean,
    val expiresAtMs: Long
)

class AuthStore(
    private val context: Context,
    private val cipher: SecretCipher = AndroidKeystoreCipher()
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val storeFile: File = File(context.filesDir, "suii_auth_store.json")
    private val lock = Any()

    private val _corruptionRecovered = MutableStateFlow(false)
    val corruptionRecovered: StateFlow<Boolean> = _corruptionRecovered.asStateFlow()

    private val _snapshot = MutableStateFlow(loadInternal())
    val snapshot: StateFlow<AuthSnapshot> = _snapshot.asStateFlow()

    private fun loadInternal(): AuthSnapshot {
        if (!storeFile.exists()) return AuthSnapshot()
        return runCatching {
            val raw = storeFile.readText()
            json.decodeFromString<AuthSnapshot>(raw)
        }.getOrElse { err ->
            AppLog.e("AuthStore", "Failed to read auth store; isolating corrupt file", err)
            DiagnosticRecorder.record(
                DiagnosticEvent.Level.ERROR,
                "AuthStore",
                "Auth snapshot unreadable, recovered clean state"
            )
            runCatching {
                val backup = File(context.filesDir, "suii_auth_store.corrupt.${System.currentTimeMillis()}")
                storeFile.renameTo(backup)
            }
            _corruptionRecovered.value = true
            AuthSnapshot()
        }
    }

    private fun persistLocked(next: AuthSnapshot) {
        val temp = File(context.filesDir, "suii_auth_store.json.tmp")
        temp.writeText(json.encodeToString(next))
        if (storeFile.exists()) storeFile.delete()
        if (!temp.renameTo(storeFile)) {
            storeFile.writeText(temp.readText())
            temp.delete()
        }
        _snapshot.value = next
    }

    suspend fun saveClientCredentials(clientId: String, clientSecret: String) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val current = _snapshot.value
            persistLocked(
                current.copy(
                    encryptedClientId = cipher.encrypt(clientId),
                    encryptedClientSecret = cipher.encrypt(clientSecret)
                )
            )
        }
    }

    fun getClientCredentials(): Pair<String, String>? {
        val s = _snapshot.value
        val id = s.encryptedClientId?.let { cipher.decrypt(it) } ?: return null
        val secret = s.encryptedClientSecret?.let { cipher.decrypt(it) } ?: return null
        return id to secret
    }

    suspend fun upsertAccount(
        id: String,
        name: String,
        email: String?,
        photoUrl: String?,
        pageId: String?,
        accessToken: String,
        refreshToken: String,
        expiresAtMs: Long,
        clientId: String,
        clientSecret: String,
        activate: Boolean = true
    ) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val record = AccountRecord(
                id = id,
                name = name,
                email = email,
                photoUrl = photoUrl,
                pageId = pageId,
                encryptedAccessToken = cipher.encrypt(accessToken),
                encryptedRefreshToken = cipher.encrypt(refreshToken),
                expiresAtMs = expiresAtMs,
                clientId = cipher.encrypt(clientId),
                clientSecret = cipher.encrypt(clientSecret)
            )
            val current = _snapshot.value
            val updatedList = current.accounts.filterNot { it.id == id } + record
            persistLocked(
                current.copy(
                    activeAccountId = if (activate || current.activeAccountId == null) id else current.activeAccountId,
                    accounts = updatedList
                )
            )
        }
    }

    suspend fun updateTokens(
        accountId: String,
        accessToken: String,
        refreshToken: String?,
        expiresAtMs: Long
    ) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val current = _snapshot.value
            val updated = current.accounts.map { acct ->
                if (acct.id == accountId) {
                    acct.copy(
                        encryptedAccessToken = cipher.encrypt(accessToken),
                        encryptedRefreshToken = if (!refreshToken.isNullOrBlank()) {
                            cipher.encrypt(refreshToken)
                        } else {
                            acct.encryptedRefreshToken
                        },
                        expiresAtMs = expiresAtMs
                    )
                } else {
                    acct
                }
            }
            persistLocked(current.copy(accounts = updated))
        }
    }

    suspend fun setActiveAccount(accountId: String?) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val current = _snapshot.value
            val valid = accountId?.takeIf { id -> current.accounts.any { it.id == id } }
            persistLocked(current.copy(activeAccountId = valid))
        }
    }

    suspend fun removeAccount(accountId: String) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val current = _snapshot.value
            val remaining = current.accounts.filterNot { it.id == accountId }
            val nextActive = if (current.activeAccountId == accountId) {
                remaining.firstOrNull()?.id
            } else {
                current.activeAccountId
            }
            persistLocked(current.copy(activeAccountId = nextActive, accounts = remaining))
        }
    }

    suspend fun clearAllAccounts() = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val current = _snapshot.value
            persistLocked(current.copy(activeAccountId = null, accounts = emptyList()))
        }
    }

    fun activeRecord(): AccountRecord? {
        val current = _snapshot.value
        val activeId = current.activeAccountId ?: return null
        return current.accounts.firstOrNull { it.id == activeId }
    }

    fun decryptAccessToken(record: AccountRecord): String? = cipher.decrypt(record.encryptedAccessToken)
    fun decryptRefreshToken(record: AccountRecord): String? = cipher.decrypt(record.encryptedRefreshToken)
    fun decryptClientCredentials(record: AccountRecord): Pair<String, String>? {
        val cid = cipher.decrypt(record.clientId) ?: return null
        val csec = cipher.decrypt(record.clientSecret) ?: return null
        return cid to csec
    }
}
