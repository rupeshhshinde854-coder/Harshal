package com.example.ui.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.net.toUri

object GuildContactConfig {
    const val WHATSAPP_PRIMARY_DISPLAY = "+91 8830575957"
    const val WHATSAPP_PRIMARY_DIGITS = "918830575957"
    const val WHATSAPP_SECONDARY_DISPLAY = "+91 9168727213"
    const val WHATSAPP_SECONDARY_DIGITS = "919168727213"
}

fun openWhatsAppSupport(
    context: Context,
    phoneDigits: String,
    prefillMessage: String = "Hello MH^LEGACY GUILD Admin, I need help with Free Fire tournament registration."
) {
    val encoded = Uri.encode(prefillMessage)
    val uri = "https://wa.me/$phoneDigits?text=$encoded".toUri()
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        copyToClipboard(context, "MH^LEGACY WhatsApp", "+$phoneDigits")
        Toast.makeText(
            context,
            "WhatsApp not found. Number copied: +$phoneDigits",
            Toast.LENGTH_SHORT
        ).show()
    }
}

fun copyToClipboard(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}

fun shareRoomAlertToWhatsApp(
    context: Context,
    tournamentTitle: String,
    modeLabel: String,
    roomId: String,
    roomPassword: String,
    message: String
) {
    val text = buildString {
        appendLine("MH^LEGACY GUILD • ROOM ALERT")
        appendLine("Match: $tournamentTitle ($modeLabel)")
        appendLine("Room ID: $roomId")
        appendLine("Password: $roomPassword")
        if (message.isNotBlank()) {
            appendLine("Note: $message")
        }
    }.trim()

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
        setPackage("com.whatsapp")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(sendIntent)
    } catch (_: Exception) {
        val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(Intent.createChooser(fallbackIntent, "Share Room Alert"))
        } catch (_: Exception) {
            copyToClipboard(context, "Room Alert", text)
        }
    }
}
