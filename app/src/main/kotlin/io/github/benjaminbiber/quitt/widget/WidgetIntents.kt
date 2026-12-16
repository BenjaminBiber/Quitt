package io.github.benjaminbiber.quitt.widget

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import io.github.benjaminbiber.quitt.MainActivity
import io.github.benjaminbiber.quitt.ui.navigation.DEEP_LINK_NEW_ENTRY

/** Ausdrückliche Intents auf die eigene App; sie beginnt jedes Mal frisch auf der gewünschten Seite. */
internal object WidgetIntents {
    private const val FRESH = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

    /** Ohne Adresse startet die App auf der Übersicht. */
    fun overview(context: Context): Intent =
        Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addFlags(FRESH)

    fun newEntry(context: Context): Intent =
        Intent(Intent.ACTION_VIEW, DEEP_LINK_NEW_ENTRY.toUri(), context, MainActivity::class.java).addFlags(FRESH)
}
