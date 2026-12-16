// LocalFileDates.kt

package com.mochyy.mochymusic.importer

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

// when a file last changed on the phone, so a local song's date added follows the order the files were saved in and not the moment mochy happened to import it.
// the media store's own date added is not used: it moves when a file is copied, moved or indexed again, while the file's modified time stays with the file
object LocalFileDates {
    /** the file's last change as the media store or its document reports it, else null when neither can be read */
    fun addedAt(context: Context, uri: Uri): LocalDateTime? =
        mediaStoreModified(context, uri) ?: documentModified(context, uri)

    // files from the phone-wide scan carry a media link, a picked or folder file only reaches media store through its document
    private fun mediaStoreModified(context: Context, uri: Uri): LocalDateTime? = runCatching {
        val media = if (uri.authority == MediaStore.AUTHORITY) uri else LocalFolders.mediaStoreUri(context, uri) ?: return null
        context.contentResolver.query(media, arrayOf(MediaStore.MediaColumns.DATE_MODIFIED), null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst() || cursor.isNull(0)) return null
            cursor.getLong(0).takeIf { it > 0L }?.let { seconds -> local(Instant.ofEpochSecond(seconds)) }
        }
    }.getOrNull()

    private fun documentModified(context: Context, uri: Uri): LocalDateTime? = runCatching {
        if (!DocumentsContract.isDocumentUri(context, uri)) return null
        context.contentResolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_LAST_MODIFIED), null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst() || cursor.isNull(0)) return null
            cursor.getLong(0).takeIf { it > 0L }?.let { millis -> local(Instant.ofEpochMilli(millis)) }
        }
    }.getOrNull()

    // the same clock LocalDateTime.now() reads, so a file's date sits right beside songs stamped at import
    private fun local(instant: Instant): LocalDateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault())
}
