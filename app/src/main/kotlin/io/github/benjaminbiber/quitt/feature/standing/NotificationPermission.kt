package io.github.benjaminbiber.quitt.feature.standing

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.edit

/**
 * Ob nach dem Speichern eines Auftrags mit „vorher fragen“ nach der Berechtigung für Benachrichtigungen
 * gefragt wird: erst ab Android 13, nur wenn sie fehlt, und nur ein einziges Mal. Nach einer Ablehnung
 * fragt Quitt nicht wieder.
 */
internal fun shouldAskNotificationPermission(sdk: Int, granted: Boolean, askedBefore: Boolean): Boolean =
    sdk >= Build.VERSION_CODES.TIRAMISU && !granted && !askedBefore

internal fun shouldAskNotificationPermission(context: Context): Boolean {
    val sdk = Build.VERSION.SDK_INT
    val granted = sdk < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    return shouldAskNotificationPermission(sdk, granted, prefs(context).getBoolean(KEY_ASKED, false))
}

internal fun markNotificationPermissionAsked(context: Context) = prefs(context).edit { putBoolean(KEY_ASKED, true) }

private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

private const val PREFS = "notification_permission"
private const val KEY_ASKED = "asked"
