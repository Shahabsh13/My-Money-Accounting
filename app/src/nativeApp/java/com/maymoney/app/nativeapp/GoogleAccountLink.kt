package com.maymoney.app.nativeapp

import android.accounts.Account
import android.app.Activity
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.maymoney.app.data.cloud.DriveAppDataClient
import com.maymoney.app.domain.model.CloudAuthResult
import com.maymoney.app.domain.model.CloudTokenResult
import com.maymoney.app.domain.repository.GoogleAccountGateway
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱) — «ورود با گوگل» نسخهٔ نصبی:
 * - هویت: Credential Manager با «Sign in with Google» ([GetSignInWithGoogleOption]، شناسهٔ کلاینت **وب** به‌عنوان serverClientId)؛ ایمیل =
 *   [GoogleIdTokenCredential.id]. شناسهٔ کلاینت اندروید (بستهٔ `com.maymoney.app` + SHA-1 کلید release) در Google Cloud ثبت است و در کد
 *   لازم نیست؛ هیچ client secret روی گوشی نیست.
 * - مجوز: Google Identity Services `AuthorizationClient` فقط برای دامنهٔ `drive.appdata`؛ کار پس‌زمینه بی‌صدا ([accessToken] با
 *   `interactive = false`) و فقط با لمس کاربر پنجرهٔ رضایت.
 * - نبود سرویس‌های گوگل (گوشی بی Play Services)، پیکربندی نادرست (کد ۱۰: APK با کلید release امضا نشده) و خطای شبکه (VPN) ⇒ پیام نرم.
 */
class GoogleAccountLink private constructor(private val app: Context) : GoogleAccountGateway {
    @Volatile private var activity: ComponentActivity? = null
    private var consent: ActivityResultLauncher<IntentSenderRequest>? = null
    @Volatile private var pendingConsent: CompletableDeferred<ActivityResult>? = null

    /** در `onCreate` Activity (پیش از STARTED) — پنجرهٔ انتخاب حساب و رضایت به Activity نیاز دارد. */
    fun attach(activity: ComponentActivity) {
        this.activity = activity
        consent = activity.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            pendingConsent?.complete(result)
            pendingConsent = null
        }
    }

    fun detach(activity: ComponentActivity) {
        if (this.activity === activity) {
            this.activity = null
            consent = null
            pendingConsent?.complete(ActivityResult(Activity.RESULT_CANCELED, null))
            pendingConsent = null
        }
    }

    private fun playServicesProblem(): String? = runCatching {
        val code = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(app)
        if (code == ConnectionResult.SUCCESS) null else PLAY_SERVICES_MISSING
    }.getOrElse { PLAY_SERVICES_MISSING }

    override suspend fun signIn(): CloudAuthResult {
        val act = activity ?: return CloudAuthResult.Failed(OPEN_APP)
        playServicesProblem()?.let { return CloudAuthResult.Unavailable(it) }
        val email = try {
            val option = GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            // B216: برگهٔ ورود گوگل را خود برنامه باز می‌کند ⇒ برگشت از آن «خروج» شمرده نمی‌شود.
            com.maymoney.app.nativepreview.ExternalFlow.mark()
            val credential = withContext(Dispatchers.Main) { CredentialManager.create(act).getCredential(act, request) }.credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleIdTokenCredential.createFrom(credential.data).id
            } else {
                return CloudAuthResult.Failed(SIGN_IN_FAILED)
            }
        } catch (e: GetCredentialCancellationException) {
            return CloudAuthResult.Cancelled
        } catch (e: NoCredentialException) {
            return CloudAuthResult.Failed(NO_ACCOUNT)
        } catch (e: GetCredentialProviderConfigurationException) {
            return CloudAuthResult.Unavailable(PLAY_SERVICES_MISSING)
        } catch (e: GetCredentialUnsupportedException) {
            return CloudAuthResult.Unavailable(PLAY_SERVICES_MISSING)
        } catch (e: GetCredentialInterruptedException) {
            return CloudAuthResult.Failed(NETWORK)
        } catch (e: GetCredentialException) {
            android.util.Log.w(TAG, "credential manager failed: ${e.type}")
            return CloudAuthResult.Failed(if (e.type.contains("NETWORK", ignoreCase = true)) NETWORK else SIGN_IN_FAILED)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w(TAG, "sign-in failed", e)
            return CloudAuthResult.Failed(SIGN_IN_FAILED)
        }
        if (email.isBlank()) return CloudAuthResult.Failed(SIGN_IN_FAILED)
        return when (val token = accessToken(email, interactive = true)) {
            is CloudTokenResult.Token -> CloudAuthResult.Linked(email)
            CloudTokenResult.NeedsSignIn -> CloudAuthResult.Failed(CONSENT_REQUIRED)
            is CloudTokenResult.Unavailable -> CloudAuthResult.Unavailable(token.message)
            is CloudTokenResult.NetworkError -> CloudAuthResult.Failed(token.message)
        }
    }

    override suspend fun accessToken(email: String, interactive: Boolean): CloudTokenResult {
        playServicesProblem()?.let { return CloudTokenResult.Unavailable(it) }
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DriveAppDataClient.SCOPE)))
            .setAccount(Account(email, GoogleAuthUtil.GOOGLE_ACCOUNT_TYPE))
            .build()
        val result: AuthorizationResult = try {
            Identity.getAuthorizationClient(app).authorize(request).await()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            return mapFailure(e)
        }
        if (!result.hasResolution()) return result.accessToken?.let { CloudTokenResult.Token(it) } ?: CloudTokenResult.NeedsSignIn
        if (!interactive) return CloudTokenResult.NeedsSignIn
        val launcher = consent ?: return CloudTokenResult.NeedsSignIn
        val sender = result.pendingIntent?.intentSender ?: return CloudTokenResult.NeedsSignIn
        val waiting = CompletableDeferred<ActivityResult>()
        pendingConsent = waiting
        val launched = withContext(Dispatchers.Main) { runCatching { launcher.launch(IntentSenderRequest.Builder(sender).build()) }.isSuccess }
        if (!launched) return CloudTokenResult.NeedsSignIn
        val answer = waiting.await()
        if (answer.resultCode != Activity.RESULT_OK) return CloudTokenResult.NeedsSignIn
        val granted = try {
            Identity.getAuthorizationClient(app).getAuthorizationResultFromIntent(answer.data)
        } catch (e: Exception) {
            return mapFailure(e)
        }
        return granted.accessToken?.let { CloudTokenResult.Token(it) } ?: CloudTokenResult.NeedsSignIn
    }

    private fun mapFailure(e: Exception): CloudTokenResult {
        val code = (e as? ApiException)?.statusCode
        android.util.Log.w(TAG, "authorization failed (status $code)")
        return when (code) {
            CommonStatusCodes.NETWORK_ERROR, CommonStatusCodes.TIMEOUT, CommonStatusCodes.INTERRUPTED -> CloudTokenResult.NetworkError(NETWORK)
            CommonStatusCodes.SIGN_IN_REQUIRED, CommonStatusCodes.RESOLUTION_REQUIRED, CommonStatusCodes.CANCELED -> CloudTokenResult.NeedsSignIn
            CommonStatusCodes.DEVELOPER_ERROR -> CloudTokenResult.Unavailable(DEVELOPER_ERROR)
            CommonStatusCodes.API_NOT_CONNECTED -> CloudTokenResult.Unavailable(PLAY_SERVICES_MISSING)
            null -> if (e is java.io.IOException) CloudTokenResult.NetworkError(NETWORK) else CloudTokenResult.NetworkError(NETWORK)
            else -> CloudTokenResult.NetworkError(NETWORK)
        }
    }

    override suspend fun invalidate(token: String) {
        withContext(Dispatchers.IO) { runCatching { GoogleAuthUtil.clearToken(app, token) } }
    }

    override suspend fun signOut() {
        runCatching { CredentialManager.create(app).clearCredentialState(ClearCredentialStateRequest()) }
    }

    companion object {
        /** شناسهٔ کلاینت وب پروژهٔ Google Cloud `keen-scion-519414-u2` (عمومی، نه راز). */
        const val WEB_CLIENT_ID = "643217085236-rgr4uov6io9jutknorfnkapigect9okt.apps.googleusercontent.com"
        private const val TAG = "MyMoneyGoogle"

        const val PLAY_SERVICES_MISSING =
            "سرویس‌های گوگل (Google Play Services) روی این گوشی در دسترس نیست؛ ورود با گوگل ممکن نیست. پشتیبان دستی و پشتیبان خودکار گوشی کار می‌کنند."
        const val NETWORK = "اتصال به گوگل برقرار نشد؛ اینترنت یا VPN را بررسی کنید و دوباره تلاش کنید."
        const val NO_ACCOUNT = "هیچ حساب گوگلی روی گوشی پیدا نشد؛ از تنظیمات گوشی یک حساب گوگل اضافه کنید."
        const val SIGN_IN_FAILED = "ورود با گوگل انجام نشد؛ دوباره تلاش کنید."
        const val CONSENT_REQUIRED = "برای پشتیبان ابری، اجازهٔ دسترسی برنامه به فضای پنهان خودش در گوگل درایو لازم است."
        const val DEVELOPER_ERROR = "پیکربندی ورود گوگل با امضای این نسخه نمی‌خواند (کد ۱۰)؛ نسخهٔ امضاشده با کلید اصلی برنامه را نصب کنید."
        const val OPEN_APP = "برای ورود با گوگل برنامه را باز کنید."

        @Volatile private var shared: GoogleAccountLink? = null

        fun get(context: Context): GoogleAccountLink =
            shared ?: synchronized(this) { shared ?: GoogleAccountLink(context.applicationContext).also { shared = it } }
    }
}

/** `Task` ⇒ suspend (بی وابستگی `kotlinx-coroutines-play-services`). */
private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}
