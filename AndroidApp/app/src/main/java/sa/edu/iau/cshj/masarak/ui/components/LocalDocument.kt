package sa.edu.iau.cshj.masarak.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.ContentResolver
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.widget.Toast
import sa.edu.iau.cshj.masarak.R
import java.io.FileNotFoundException

fun openLocalDocument(context: Context, reference: String?, mimeType: String? = null) {
    val uri = reference?.takeIf(String::isNotBlank)?.let(Uri::parse)
    if (uri?.scheme != "content") {
        showDocumentError(context, R.string.document_unavailable)
        return
    }

    try {
        val descriptor = context.contentResolver.openAssetFileDescriptor(uri, "r")
            ?: throw FileNotFoundException()
        descriptor.close()
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, context.contentResolver.getType(uri) ?: mimeType ?: "*/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        intent.clipData = ClipData.newRawUri(null, uri)
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        showDocumentError(context, R.string.document_no_reader)
    } catch (_: SecurityException) {
        showDocumentError(context, R.string.document_permission_lost)
    } catch (_: java.io.IOException) {
        showDocumentError(context, R.string.document_unavailable)
    } catch (_: IllegalArgumentException) {
        showDocumentError(context, R.string.document_unavailable)
    }
}

fun retainLocalDocument(context: Context, uri: Uri): Boolean {
    return try {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        true
    } catch (_: SecurityException) {
        showDocumentError(context, R.string.document_cannot_keep_access)
        false
    } catch (_: IllegalArgumentException) {
        showDocumentError(context, R.string.document_cannot_keep_access)
        false
    }
}

internal data class LocalDocumentDetails(val name: String, val mimeType: String, val sizeBytes: Long)

internal suspend fun readLocalDocumentDetails(
    resolver: ContentResolver,
    uri: Uri,
    fallbackName: String
): LocalDocumentDetails = withContext(Dispatchers.IO) {
    var name = fallbackName
    var size: Long? = null
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                name = cursor.getString(0)?.takeIf(String::isNotBlank) ?: fallbackName
                size = if (cursor.isNull(1)) null else cursor.getLong(1).takeIf { it >= 0 }
            }
        }
    val descriptor = resolver.openAssetFileDescriptor(uri, "r") ?: throw FileNotFoundException()
    val length = descriptor.use { it.length.coerceAtLeast(0L) }
    LocalDocumentDetails(name, resolver.getType(uri) ?: "application/octet-stream", size ?: length)
}

private fun showDocumentError(context: Context, message: Int) {
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
}
