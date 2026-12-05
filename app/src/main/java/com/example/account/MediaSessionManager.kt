package com.example.account

import com.example.core.ContentSnapshots
import com.example.core.PreferenceStore
import com.example.diagnostics.DiagnosticEvent
import com.example.diagnostics.DiagnosticRecorder
import com.liskovsoft.youtubeapi.videoinfo.V2.Account
import com.liskovsoft.youtubeapi.videoinfo.V2.HttpClient
import com.liskovsoft.youtubeapi.videoinfo.V2.RequestContext
import com.liskovsoft.youtubeapi.videoinfo.V2.SignInClient
import com.liskovsoft.youtubeapi.videoinfo.V2.SignInCode
import com.liskovsoft.youtubeapi.videoinfo.V2.loadAccounts
import com.liskovsoft.youtubeapi.videoinfo.V2.loadSignInCode
import com.liskovsoft.youtubeapi.videoinfo.V2.loadSignInCredentials
import com.liskovsoft.youtubeapi.videoinfo.V2.pollSignIn
import com.liskovsoft.youtubeapi.videoinfo.V2.refreshAccessToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

sealed class SignInFlowState {
    data object Idle : SignInFlowState()
    data object RequestingCode : SignInFlowState()
    data class WaitingForUser(
        val userCode: String,
        val verificationUrl: String,
        val expiresAtMs: Long,
        val statusText: String = "Enter this code on another device"
    ) : SignInFlowState()
    data class SignedIn(val accountName: String) : SignInFlowState()
    data class Error(val message: String) : SignInFlowState()
}

data class SessionState(
    val activeAccount: AuthAccountUi? = null,
    val accounts: List<AuthAccountUi> = emptyList(),
    val privateBrowsing: Boolean = false,
    val requestContext: RequestContext = RequestContext(),
    val generation: Long = 1L
) {
    val isSignedIn: Boolean get() = activeAccount != null && !privateBrowsing && requestContext.signedIn
    val accountScope: String get() = when {
        privateBrowsing -> "incognito"
        activeAccount != null -> "acct:${activeAccount.id}"
        else -> "guest"
    }
}

class MediaSessionManager(
    private val authStore: AuthStore,
    private val preferenceStore: PreferenceStore,
    private val snapshots: ContentSnapshots,
    private val httpProvider: () -> HttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val generationCounter = AtomicLong(1L)
    private val refreshMutex = Mutex()
    private val signInCancelled = AtomicBoolean(false)
    private var signInJob: Job? = null

    @Volatile
    private var latestLanguageTag: String = ""

    @Volatile
    private var latestPrivateBrowsing: Boolean = false

    private val _session = MutableStateFlow(buildSession(authStore.snapshot.value, privateBrowsing = false))
    val session: StateFlow<SessionState> = _session.asStateFlow()

    private val _signInState = MutableStateFlow<SignInFlowState>(SignInFlowState.Idle)
    val signInState: StateFlow<SignInFlowState> = _signInState.asStateFlow()

    init {
        scope.launch {
            preferenceStore.settingsFlow.collectLatest { settings ->
                val changed = settings.languageTag != latestLanguageTag ||
                    settings.privateBrowsing != latestPrivateBrowsing
                latestLanguageTag = settings.languageTag
                latestPrivateBrowsing = settings.privateBrowsing
                if (changed) {
                    emitUpdatedSession(bumpGeneration = true)
                }
            }
        }
        scope.launch {
            authStore.snapshot.collectLatest { snap ->
                emitUpdatedSession(bumpGeneration = false, snap = snap)
            }
        }
    }

    private fun resolveLocale(): Pair<String, String> {
        val tag = latestLanguageTag.ifBlank { Locale.getDefault().toLanguageTag() }
        val locale = Locale.forLanguageTag(tag)
        val lang = locale.language.ifBlank { "en" }
        val region = locale.country.ifBlank { "US" }
        return lang to region
    }

    private fun buildSession(snap: AuthSnapshot, privateBrowsing: Boolean): SessionState {
        val (lang, region) = resolveLocale()
        val gen = generationCounter.get()
        val accountsUi = snap.accounts.map { rec ->
            AuthAccountUi(
                id = rec.id,
                name = rec.name,
                email = rec.email,
                photoUrl = rec.photoUrl,
                pageId = rec.pageId,
                isActive = rec.id == snap.activeAccountId,
                expiresAtMs = rec.expiresAtMs
            )
        }
        val activeRec = snap.activeAccountId?.let { id -> snap.accounts.firstOrNull { it.id == id } }
        val decryptedToken = if (!privateBrowsing && activeRec != null) {
            authStore.decryptAccessToken(activeRec)
        } else {
            null
        }
        val reqCtx = RequestContext(
            accountId = if (privateBrowsing || decryptedToken == null) null else activeRec?.id,
            accessToken = decryptedToken,
            language = lang,
            region = region,
            generation = gen,
            onBehalfOfUser = if (privateBrowsing) null else activeRec?.pageId
        )
        val activeUi = if (privateBrowsing) null else accountsUi.firstOrNull { it.isActive }
        return SessionState(
            activeAccount = activeUi,
            accounts = accountsUi,
            privateBrowsing = privateBrowsing,
            requestContext = reqCtx,
            generation = gen
        )
    }

    private fun emitUpdatedSession(
        bumpGeneration: Boolean,
        snap: AuthSnapshot = authStore.snapshot.value
    ) {
        if (bumpGeneration) generationCounter.incrementAndGet()
        _session.value = buildSession(snap, latestPrivateBrowsing)
    }

    suspend fun currentRequestContext(): RequestContext {
        val current = _session.value
        if (current.privateBrowsing) return current.requestContext
        val rec = authStore.activeRecord() ?: return current.requestContext
        val now = System.currentTimeMillis()
        if (rec.expiresAtMs - now < 120_000L) {
            refreshActiveTokenIfNeeded(rec)
        }
        return _session.value.requestContext
    }

    private suspend fun refreshActiveTokenIfNeeded(record: AccountRecord) {
        refreshMutex.withLock {
            val latest = authStore.activeRecord() ?: return
            if (latest.id != record.id) return
            if (latest.expiresAtMs - System.currentTimeMillis() >= 120_000L) return

            val refresh = authStore.decryptRefreshToken(latest) ?: return
            val creds = authStore.decryptClientCredentials(latest) ?: return
            val signInClient = buildSignInClient(creds.first, creds.second)
            val reply = withContext(Dispatchers.IO) {
                refreshAccessToken(
                    refresh,
                    signInClient,
                    httpProvider(),
                    System.currentTimeMillis()
                )
            }
            val token = reply.value
            if (token != null) {
                authStore.updateTokens(
                    accountId = latest.id,
                    accessToken = token.accessToken,
                    refreshToken = token.refreshToken,
                    expiresAtMs = token.expiresAtMs
                )
                emitUpdatedSession(bumpGeneration = false)
                DiagnosticRecorder.record(DiagnosticEvent.Level.INFO, "Auth", "Refreshed OAuth access token")
            } else {
                DiagnosticRecorder.record(
                    DiagnosticEvent.Level.WARN,
                    "Auth",
                    "Token refresh failed: ${reply.error?.detail ?: "unknown"}"
                )
            }
        }
    }

    fun startDeviceCodeSignIn() {
        signInJob?.cancel()
        signInCancelled.set(false)
        signInJob = scope.launch {
            _signInState.value = SignInFlowState.RequestingCode
            val http = httpProvider()

            var creds = authStore.getClientCredentials()
            if (creds == null) {
                val boot = loadSignInCredentials(http)
                val valCreds = boot.value
                if (valCreds == null) {
                    _signInState.value = SignInFlowState.Error(
                        boot.error?.detail ?: "Unable to obtain OAuth client credentials from YouTube."
                    )
                    return@launch
                }
                creds = valCreds.clientId to valCreds.clientSecret
                authStore.saveClientCredentials(creds.first, creds.second)
            }

            val client = buildSignInClient(creds.first, creds.second)
            val codeResult = loadSignInCode(client, http, System.currentTimeMillis())
            val signInCode: SignInCode? = codeResult.value
            if (signInCode == null) {
                _signInState.value = SignInFlowState.Error(
                    codeResult.error?.detail ?: "Could not request Google TV sign-in code."
                )
                return@launch
            }

            _signInState.value = SignInFlowState.WaitingForUser(
                userCode = signInCode.userCode,
                verificationUrl = signInCode.verificationUrl,
                expiresAtMs = signInCode.expiresAtMs
            )

            val tokenRes = pollSignIn(
                signInCode,
                client,
                http,
                { System.currentTimeMillis() },
                { ms -> Thread.sleep(ms.coerceAtLeast(1000L)) },
                { signInCancelled.get() }
            )

            if (signInCancelled.get()) {
                _signInState.value = SignInFlowState.Idle
                return@launch
            }

            val token = tokenRes.value
            if (token == null) {
                _signInState.value = SignInFlowState.Error(
                    tokenRes.error?.detail ?: "Sign-in expired or declined."
                )
                return@launch
            }

            // Load accounts associated with this OAuth token
            val tempCtx = RequestContext(
                accountId = "pending",
                accessToken = token.accessToken,
                language = resolveLocale().first,
                region = resolveLocale().second,
                generation = generationCounter.incrementAndGet()
            )
            val accountsRes = loadAccounts(tempCtx, http)
            val fetchedAccounts: List<Account> = accountsRes.value.orEmpty()
            val primary = fetchedAccounts.firstOrNull { it.selected && !it.disabled }
                ?: fetchedAccounts.firstOrNull { !it.disabled }
                ?: fetchedAccounts.firstOrNull()

            val refreshTok = token.refreshToken.orEmpty()
            if (fetchedAccounts.isEmpty()) {
                val fallbackId = "yt_${UUID.randomUUID().toString().take(8)}"
                authStore.upsertAccount(
                    id = fallbackId,
                    name = "YouTube Account",
                    email = null,
                    photoUrl = null,
                    pageId = null,
                    accessToken = token.accessToken,
                    refreshToken = refreshTok,
                    expiresAtMs = token.expiresAtMs,
                    clientId = creds.first,
                    clientSecret = creds.second,
                    activate = true
                )
                snapshots.clearAll()
                emitUpdatedSession(bumpGeneration = true)
                _signInState.value = SignInFlowState.SignedIn("YouTube Account")
                return@launch
            }

            fetchedAccounts.forEachIndexed { idx, acct ->
                val acctId = acct.id ?: "yt_${idx}_${UUID.randomUUID().toString().take(6)}"
                val isTarget = primary?.id == acct.id || (primary == null && idx == 0)
                authStore.upsertAccount(
                    id = acctId,
                    name = acct.name.orEmpty().ifBlank { "YouTube Channel" },
                    email = acct.email,
                    photoUrl = acct.photo,
                    pageId = acct.pageId,
                    accessToken = token.accessToken,
                    refreshToken = refreshTok,
                    expiresAtMs = token.expiresAtMs,
                    clientId = creds.first,
                    clientSecret = creds.second,
                    activate = isTarget
                )
            }
            snapshots.clearAll()
            emitUpdatedSession(bumpGeneration = true)
            _signInState.value = SignInFlowState.SignedIn(primary?.name ?: "YouTube Account")
            DiagnosticRecorder.record(DiagnosticEvent.Level.INFO, "Auth", "Signed in successfully")
        }
    }

    fun cancelSignIn() {
        signInCancelled.set(true)
        signInJob?.cancel()
        _signInState.value = SignInFlowState.Idle
    }

    fun resetSignInState() {
        _signInState.value = SignInFlowState.Idle
    }

    suspend fun switchAccount(accountId: String?) {
        val oldScope = _session.value.accountScope
        authStore.setActiveAccount(accountId)
        snapshots.invalidateScope(oldScope)
        emitUpdatedSession(bumpGeneration = true)
        DiagnosticRecorder.record(DiagnosticEvent.Level.INFO, "Auth", "Switched active account")
    }

    suspend fun signOutAccount(accountId: String) {
        val oldScope = _session.value.accountScope
        authStore.removeAccount(accountId)
        snapshots.invalidateScope(oldScope)
        emitUpdatedSession(bumpGeneration = true)
    }

    suspend fun signOutAll() {
        authStore.clearAllAccounts()
        snapshots.clearAll()
        emitUpdatedSession(bumpGeneration = true)
    }

    private fun buildSignInClient(clientId: String, clientSecret: String): SignInClient {
        val deviceId = "suii_tube_${android.os.Build.MODEL.filter { it.isLetterOrDigit() }.take(10)}"
        return SignInClient(
            clientId = clientId,
            clientSecret = clientSecret,
            deviceId = deviceId,
            modelName = "Suii Tube Android",
            scope = "http://gdata.youtube.com https://www.googleapis.com/auth/youtube-paid-content"
        )
    }
}
