package com.example.security

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp

private const val TAG = "AppCheckInit"

/**
 * Initialise Firebase puis configure App Check selon la variante (Debug ou Release).
 * Doit impérativement être appelée dans MainActivity.onCreate() avant setContent et tout ViewModel.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        AppCheckInstaller.install(context, intent)
    } catch (e: Exception) {
        Log.e(TAG, "Échec de l'initialisation de Firebase App Check", e)
    }
}
