package io.github.benjaminbiber.quitt.contacts

import android.Manifest
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Contacts
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Liest Kontakte über den ContentResolver: eine Abfrage für Kontakte, eine für alle Nummern. */
class AndroidContactsSource(private val context: Context, private val io: CoroutineDispatcher) : ContactsSource {
    private val resolver: ContentResolver get() = context.contentResolver

    override fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    override suspend fun all(): List<DeviceContact> = if (hasPermission()) query() else emptyList()

    override suspend fun byLookupKeys(keys: Collection<String>): Map<String, DeviceContact> {
        if (!hasPermission() || keys.isEmpty()) return emptyMap()
        val wanted = keys.toSet()
        return query().filter { it.lookupKey in wanted }.associateBy { it.lookupKey }
    }

    override suspend fun fromPickResult(uri: Uri): DeviceContact? = withContext(io) {
        resolver.query(uri, CONTACT_COLUMNS, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.toContact(phone = null) else null
        }
    }

    private suspend fun query(): List<DeviceContact> = withContext(io) {
        val phones = phonesByLookupKey()
        resolver.query(Contacts.CONTENT_URI, CONTACT_COLUMNS, null, null, Contacts.SORT_KEY_PRIMARY)
            ?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val key = cursor.string(Contacts.LOOKUP_KEY) ?: continue
                        cursor.toContact(phones[key])?.let(::add)
                    }
                }
            }
            .orEmpty()
    }

    /** Je Kontakt eine Nummer, bevorzugt die Hauptnummer, sonst eine mobile, sonst die erste. */
    private fun phonesByLookupKey(): Map<String, String> {
        val best = HashMap<String, Pair<Int, String>>()
        resolver.query(Phone.CONTENT_URI, PHONE_COLUMNS, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val key = cursor.string(Phone.LOOKUP_KEY) ?: continue
                val number = cursor.string(Phone.NUMBER)?.takeIf { it.isNotBlank() } ?: continue
                val rank = when {
                    cursor.int(Phone.IS_SUPER_PRIMARY) == 1 -> 0
                    cursor.int(Phone.TYPE) == Phone.TYPE_MOBILE -> 1
                    else -> 2
                }
                val current = best[key]
                if (current == null || rank < current.first) best[key] = rank to number
            }
        }
        return best.mapValues { it.value.second }
    }

    private fun Cursor.toContact(phone: String?): DeviceContact? {
        val key = string(Contacts.LOOKUP_KEY) ?: return null
        val name = string(Contacts.DISPLAY_NAME_PRIMARY)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return DeviceContact(lookupKey = key, name = name, photoUri = string(Contacts.PHOTO_URI), phone = phone)
    }

    private fun Cursor.string(column: String): String? =
        getColumnIndex(column).takeIf { it >= 0 }?.let { if (isNull(it)) null else getString(it) }

    private fun Cursor.int(column: String): Int =
        getColumnIndex(column).takeIf { it >= 0 }?.let { if (isNull(it)) 0 else getInt(it) } ?: 0

    private companion object {
        val CONTACT_COLUMNS = arrayOf(Contacts.LOOKUP_KEY, Contacts.DISPLAY_NAME_PRIMARY, Contacts.PHOTO_URI)
        val PHONE_COLUMNS = arrayOf(Phone.LOOKUP_KEY, Phone.NUMBER, Phone.TYPE, Phone.IS_SUPER_PRIMARY)
    }
}
