package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.text.DecimalFormat
import kotlin.math.log10
import kotlin.math.pow

object FormatUtils {

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        val pattern = if (digitGroups == 0) "#,##0" else "#,##0.0"
        return "${DecimalFormat(pattern).format(value)} ${units[digitGroups]}"
    }

    fun formatShortDate(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return "-"
        return isoDate.substringBefore("T")
    }

    fun openExternalUrl(context: Context, url: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openEmail(context: Context, email: String, subject: String): Boolean {
        return runCatching {
            val uri = Uri.parse("mailto:$email?subject=${Uri.encode(subject)}")
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
