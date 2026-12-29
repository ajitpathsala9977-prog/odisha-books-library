package com.ajit.odishabookslibrary.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.util.Locale

object PdfActionsHelper {

    fun openPdfExternally(context: Context, file: File, title: String) {
        if (!file.exists()) {
            Toast.makeText(context, "Local PDF copy not found.", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Open \"$title\""))
        }.onFailure {
            Toast.makeText(context, "No external PDF viewer installed.", Toast.LENGTH_SHORT).show()
        }
    }

    fun sharePdf(context: Context, file: File, title: String) {
        if (!file.exists()) {
            Toast.makeText(context, "Local PDF copy not found.", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "$title — shared from Odisha Books Library")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share PDF"))
        }.onFailure {
            Toast.makeText(context, "Unable to share this PDF.", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareApp(context: Context) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Odisha Books Library")
            putExtra(Intent.EXTRA_TEXT, AppConfig.SHARE_APP_TEXT)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share Odisha Books Library"))
        }
    }

    fun openWhatsApp(context: Context, customNumber: String = AppConfig.WHATSAPP_NUMBER): Boolean {
        val clean = customNumber.filter { it.isDigit() }
        if (clean.length < 8) return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$clean"))
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        }
    }
}
