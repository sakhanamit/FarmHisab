package com.farm.hisab

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed class DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome()
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthOutcome()
    data class Failed(val message: String) : DriveAuthOutcome()
}

/**
 * Handles Google OAuth 2.0 authorization via Play Services [Identity.getAuthorizationClient]
 * using the least-privilege `drive.appdata` scope. Access tokens are held in memory only
 * and never persisted to SharedPreferences or disk.
 */
object GoogleDriveOAuthHelper {
    private const val PREFS = "farmhisab_prefs"
    private const val KEY_DRIVE_CONNECTED = "drive_oauth_connected"

    fun isConnected(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_DRIVE_CONNECTED, false)
    }

    fun markConnected(context: Context, connected: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DRIVE_CONNECTED, connected)
            .apply()
    }

    suspend fun requestAuthorization(context: Context): DriveAuthOutcome {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(GoogleDriveBackupClient.DRIVE_APPDATA_SCOPE)))
            .build()

        return suspendCancellableCoroutine { cont ->
            Identity.getAuthorizationClient(context)
                .authorize(request)
                .addOnSuccessListener { result ->
                    if (!cont.isActive) return@addOnSuccessListener
                    val token = result.accessToken
                    val pendingIntent = result.pendingIntent
                    when {
                        result.hasResolution() && pendingIntent != null -> {
                            cont.resume(DriveAuthOutcome.NeedsConsent(pendingIntent))
                        }
                        !token.isNullOrBlank() -> {
                            markConnected(context, true)
                            cont.resume(DriveAuthOutcome.Authorized(token))
                        }
                        else -> {
                            cont.resume(DriveAuthOutcome.Failed("Google Drive authorization returned no token"))
                        }
                    }
                }
                .addOnFailureListener { e ->
                    if (!cont.isActive) return@addOnFailureListener
                    cont.resume(DriveAuthOutcome.Failed(friendlyAuthError(e)))
                }
        }
    }

    fun extractTokenFromIntent(context: Context, data: Intent?): DriveAuthOutcome {
        if (data == null) {
            return DriveAuthOutcome.Failed("Google Drive sign-in was cancelled")
        }
        return try {
            val result = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                markConnected(context, true)
                DriveAuthOutcome.Authorized(token)
            } else {
                DriveAuthOutcome.Failed("Google Drive permission was not granted")
            }
        } catch (e: Exception) {
            DriveAuthOutcome.Failed(friendlyAuthError(e))
        }
    }

    private fun friendlyAuthError(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        return when {
            raw.contains("UNREGISTERED_ON_API_CONSOLE", ignoreCase = true) ||
                raw.contains("DEVELOPER_ERROR", ignoreCase = true) ||
                raw.contains("10:", ignoreCase = true) ->
                "Google Drive Cloud OAuth is not yet registered in Google Cloud Console for this app's signing key. Use 'Save to Files / Local Storage' for now, or register com.farm.hisab in Cloud Console."
            raw.contains("NETWORK_ERROR", ignoreCase = true) ->
                "Network unavailable. Connect to the internet and try again."
            raw.isNotBlank() -> raw
            else -> "Google Drive OAuth unavailable on this device"
        }
    }
}
