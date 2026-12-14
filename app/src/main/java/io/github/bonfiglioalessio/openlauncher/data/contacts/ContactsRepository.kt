package io.github.bonfiglioalessio.openlauncher.data.contacts

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.bonfiglioalessio.openlauncher.data.model.SearchContact
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads contact names for Search. Opt-in (Settings → Search contacts) and READ_CONTACTS only;
 * names stay in memory while Search is open and are never written to disk.
 */
@Singleton
class ContactsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    /** All contacts with a name, or an empty list without permission. Call off the main thread. */
    fun searchableContacts(): List<SearchContact> {
        if (!hasPermission()) return emptyList()
        return runCatching {
            context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                arrayOf(
                    ContactsContract.Contacts._ID,
                    ContactsContract.Contacts.LOOKUP_KEY,
                    ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                ),
                "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} IS NOT NULL",
                null,
                null,
            )?.use { cursor ->
                val result = ArrayList<SearchContact>(cursor.count)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(2)?.trim().orEmpty()
                    val lookupKey = cursor.getString(1) ?: continue
                    if (name.isEmpty()) continue
                    result.add(SearchContact(id = cursor.getLong(0), lookupKey = lookupKey, name = name))
                }
                result
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    /** Opens [contact] in the contacts app; false when none can show it. */
    fun open(contact: SearchContact): Boolean = runCatching {
        val uri = ContactsContract.Contacts.getLookupUri(contact.id, contact.lookupKey)
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess
}
