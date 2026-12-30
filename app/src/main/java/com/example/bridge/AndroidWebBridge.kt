package com.example.bridge

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.webkit.JavascriptInterface
import androidx.core.content.edit
import java.util.Locale

class AndroidWebBridge(private val context: Context) {

    private val prefs by lazy {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    @JavascriptInterface
    fun copyToClipboard(text: String): Boolean {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            val clip = ClipData.newPlainText(CLIP_LABEL, text)
            clipboard.setPrimaryClip(clip)
            true
        } catch (_: Exception) {
            false
        }
    }

    @JavascriptInterface
    fun getDeviceInfo(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val displayModel = if (manufacturer.isNotEmpty() && model.startsWith(manufacturer, ignoreCase = true)) {
            model
        } else if (manufacturer.isNotEmpty()) {
            val formattedMfg = manufacturer.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
            }
            "$formattedMfg $model"
        } else {
            model.ifEmpty { "Android Device" }
        }
        val osVersion = Build.VERSION.RELEASE.orEmpty().trim()
        return if (osVersion.isNotEmpty()) {
            "$displayModel • Android $osVersion"
        } else {
            displayModel
        }
    }

    @JavascriptInterface
    fun isLicensed(): Boolean {
        return prefs.getBoolean(KEY_LICENSED, false)
    }

    @JavascriptInterface
    fun setLicensed(licensed: Boolean) {
        prefs.edit { putBoolean(KEY_LICENSED, licensed) }
    }

    companion object {
        const val BRIDGE_NAME = "AndroidBridge"
        private const val PREFS_NAME = "mutaaqib_prefs"
        private const val KEY_LICENSED = "mutaaqib_licensed"
        private const val CLIP_LABEL = "device_info"
    }
}
