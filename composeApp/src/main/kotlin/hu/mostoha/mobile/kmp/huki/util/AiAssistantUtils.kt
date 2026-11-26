package hu.mostoha.mobile.kmp.huki.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import co.touchlab.kermit.Logger
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.AiAssistant

private const val CHATGPT_PACKAGE = "com.openai.chatgpt"
private const val GEMINI_PACKAGE = "com.google.android.apps.bard"
private const val CHATGPT_WEB_URL = "https://chatgpt.com/?q="
private const val GEMINI_WEB_URL = "https://gemini.google.com/app"

/**
 * Hands the prompt to the assistant's app, which puts it in its composer unsent. Without the app the prompt also goes
 * to the clipboard: Gemini's web link can't take it, ChatGPT's may cut a prompt this long.
 */
fun Context.openAiAssistant(assistant: AiAssistant, prompt: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, prompt)
        setPackage(assistant.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Logger.w(throwable = e) { "AiAssistant: ${assistant.value} app not found, opening the web" }
        when (assistant) {
            AiAssistant.CHATGPT -> {
                copyToClipboard(prompt)
                openUrl(CHATGPT_WEB_URL + Uri.encode(prompt))
            }
            AiAssistant.GEMINI -> {
                copyToClipboard(prompt)
                openUrl(GEMINI_WEB_URL)
            }
        }
    }
}

/**
 * Android 13+ confirms a copy itself, older versions get a toast.
 */
fun Context.copyAiRoutePrompt(prompt: String) {
    copyToClipboard(prompt)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(this, resolveMoko(SharedRes.strings.ai_route_planner_prompt_copied), Toast.LENGTH_SHORT).show()
    }
}

private fun Context.copyToClipboard(text: String) {
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(null, text))
}

private val AiAssistant.packageName: String
    get() = when (this) {
        AiAssistant.CHATGPT -> CHATGPT_PACKAGE
        AiAssistant.GEMINI -> GEMINI_PACKAGE
    }
