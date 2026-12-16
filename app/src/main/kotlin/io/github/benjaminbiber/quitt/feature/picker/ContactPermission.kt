package io.github.benjaminbiber.quitt.feature.picker

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit

/** Wo die Kontakte-Berechtigung steht; bestimmt, was der Picker anbietet. */
enum class ContactPermission { Granted, NotAsked, Denied, DeniedPermanently }

/**
 * Android unterscheidet „noch nie gefragt“ und „dauerhaft abgelehnt“ nicht selbst: beide Male ist
 * [showRationale] falsch. Deshalb merkt sich die App, ob sie schon gefragt hat.
 */
internal fun contactPermission(granted: Boolean, askedBefore: Boolean, showRationale: Boolean): ContactPermission =
    when {
        granted -> ContactPermission.Granted
        !askedBefore -> ContactPermission.NotAsked
        showRationale -> ContactPermission.Denied
        else -> ContactPermission.DeniedPermanently
    }

internal fun currentContactPermission(context: Context): ContactPermission {
    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
        PackageManager.PERMISSION_GRANTED
    val activity = context.findActivity()
    val rationale = activity != null &&
        ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_CONTACTS)
    return contactPermission(granted, askedBefore = prefs(context).getBoolean(KEY_ASKED, false), rationale)
}

internal fun markContactPermissionAsked(context: Context) = prefs(context).edit { putBoolean(KEY_ASKED, true) }

internal fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    )
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private const val PREFS = "contact_permission"
private const val KEY_ASKED = "asked"
