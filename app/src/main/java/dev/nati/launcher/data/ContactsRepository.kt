package dev.nati.launcher.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ContactHit(val name: String, val lookupUri: Uri)

class ContactsRepository(private val context: Context) {
    fun hasPermission() = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
        PackageManager.PERMISSION_GRANTED

    suspend fun search(query: String, limit: Int = 5): List<ContactHit> = withContext(Dispatchers.IO) {
        if (query.isBlank() || !hasPermission()) return@withContext emptyList()
        val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_FILTER_URI, Uri.encode(query))
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.LOOKUP_KEY, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
                null, null, null,
            )?.use { c ->
                buildList {
                    while (c.moveToNext() && size < limit) {
                        val uriFor = ContactsContract.Contacts.getLookupUri(c.getLong(0), c.getString(1))
                        add(ContactHit(c.getString(2).orEmpty(), uriFor))
                    }
                }
            }.orEmpty()
        }.getOrDefault(emptyList())
    }
}
