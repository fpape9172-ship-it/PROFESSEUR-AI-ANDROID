package com.example.security

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

/**
 * Variante Release uniquement : utilise reCAPTCHA Enterprise.
 * Aucun jeton ni provider Debug n'est référencé dans la version Release.
 */
internal object AppCheckInstaller {
    @Suppress("UNUSED_PARAMETER")
    fun install(context: Context, intent: Intent?) {
        val resId = context.resources.getIdentifier(
            RECAPTCHA_SITE_KEY_RES,
            "string",
            context.packageName
        )
        if (resId == 0) {
            Log.e(TAG, "Ressource recaptcha_site_key introuvable dans le paquet Release.")
            return
        }
        val siteKey = context.getString(resId)
        if (siteKey.isBlank()) {
            Log.e(TAG, "La ressource recaptcha_site_key est vide.")
            return
        }
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
        )
        Log.i(TAG, "RecaptchaAppCheckProviderFactory installé (variante Release).")
    }
}
