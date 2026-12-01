package hu.mostoha.mobile.kmp.huki.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import co.touchlab.kermit.Logger
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.AiAssistant

private const val CHATGPT_PACKAGE = "com.openai.chatgpt"
private const val GEMINI_PACKAGE = "com.google.android.apps.bard"
private const val GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"
private const val CHATGPT_WEB_URL = "https://chatgpt.com/?prompt="
private const val GEMINI_WEB_URL = "https://gemini.google.com/app"

/**
 * Hands the prompt to the assistant's app, which puts it in its composer unsent. Without the app the prompt also goes
 * to the clipboard: Gemini's web link can't take it, ChatGPT's may cut a prompt this long.
 */
fun Context.openAiAssistant(assistant: AiAssistant, prompt: String) {
    try {
        AiRouteClipboard.markSeen(this)
        startActivity(assistant.sendIntent(prompt))
    } catch (e: ActivityNotFoundException) {
        Logger.w(throwable = e) { "AiAssistant: ${assistant.value} app not found, opening the web" }
        when (assistant) {
            AiAssistant.CHATGPT -> {
                copyToClipboard(prompt)
                openUrl(CHATGPT_WEB_URL + Uri.encode(prompt))
            }
            AiAssistant.GEMINI -> {
                copyToClipboard(prompt)
                showToast(resolveMoko(SharedRes.strings.ai_route_planner_paste_in_gemini), Toast.LENGTH_LONG)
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
        showToast(resolveMoko(SharedRes.strings.ai_route_planner_prompt_copied), Toast.LENGTH_SHORT)
    }
}

/**
 * Needs the assistant packages in the manifest's `<queries>`, otherwise Android 11+ hides them. Without its own app,
 * Gemini may still be built into the Google app, which then opens Gemini's web links.
 */
fun Context.isAiAssistantInstalled(assistant: AiAssistant): Boolean {
    val canTakePrompt =
        packageManager.resolveActivity(assistant.sendIntent(prompt = ""), PackageManager.MATCH_DEFAULT_ONLY) != null
    return when (assistant) {
        AiAssistant.CHATGPT -> canTakePrompt
        AiAssistant.GEMINI -> canTakePrompt || opensGeminiWebInGoogleApp()
    }
}

/**
 * The Google app owns Gemini's verified web links, so they open there even though Chrome can also take them.
 */
private fun Context.opensGeminiWebInGoogleApp(): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GEMINI_WEB_URL)).addCategory(Intent.CATEGORY_BROWSABLE)
    return packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        .any { it.activityInfo.packageName == GOOGLE_APP_PACKAGE }
}

private fun AiAssistant.sendIntent(prompt: String): Intent =
    Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, prompt)
        setPackage(packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

private fun Context.showToast(text: String, duration: Int) {
    Toast.makeText(this, text, duration).show()
}

private fun Context.copyToClipboard(text: String) {
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(null, text))
    AiRouteClipboard.markSeen(this)
}

private val AiAssistant.packageName: String
    get() = when (this) {
        AiAssistant.CHATGPT -> CHATGPT_PACKAGE
        AiAssistant.GEMINI -> GEMINI_PACKAGE
    }
