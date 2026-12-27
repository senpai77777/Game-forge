package com.example.app

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

data class AppCheckStatus(
    val initialized: Boolean,
    val mode: String,
    val detail: String,
)

@Volatile
var lastAppCheckStatus: AppCheckStatus = AppCheckStatus(
    initialized = false,
    mode = "Pending",
    detail = "App Check has not been initialized yet."
)
    private set

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() ensures debug token is stored before provider reads it.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            lastAppCheckStatus = AppCheckStatus(
                initialized = true,
                mode = "Debug Provider",
                detail = if (!debugToken.isNullOrEmpty()) {
                    "Configured with launch debug token."
                } else {
                    "Debug provider active (no launch token extra provided)."
                }
            )
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank() && siteKey != "recaptcha-site-key-pending-publish") {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    lastAppCheckStatus = AppCheckStatus(
                        initialized = true,
                        mode = "reCAPTCHA Enterprise",
                        detail = "Release App Check attestation active."
                    )
                } else {
                    Log.e(TAG, "recaptcha_site_key resource is blank or pending publish.")
                    lastAppCheckStatus = AppCheckStatus(
                        initialized = false,
                        mode = "Pending Publish",
                        detail = "Release reCAPTCHA site key is not finalized yet."
                    )
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found.")
                lastAppCheckStatus = AppCheckStatus(
                    initialized = false,
                    mode = "Missing Key",
                    detail = "recaptcha_site_key resource not found."
                )
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
        lastAppCheckStatus = AppCheckStatus(
            initialized = false,
            mode = "Unavailable",
            detail = e.localizedMessage ?: "App Check initialization failed."
        )
    }
}
