package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import com.example.auth.findActivity

/**
 * ContextWrapper that preserves the underlying ComponentActivity as its baseContext while
 * supplying localized Resources/Assets for live in-app language switching.
 *
 * Unlike raw Context.createConfigurationContext() (which returns a non-Activity ContextImpl
 * that breaks Dialog/ModalBottomSheet Window tokens, rememberLauncherForActivityResult, and
 * startActivity calls), this wrapper delegates Activity/Window/Registry lookups to the Activity.
 */
class LocalizedActivityContextWrapper(
    base: Context,
    private val localizedConfig: Configuration
) : ContextWrapper(base) {

    private val localizedResources: Resources by lazy {
        base.createConfigurationContext(localizedConfig).resources
    }

    override fun getResources(): Resources = localizedResources

    override fun getAssets(): AssetManager = localizedResources.assets

    override fun createConfigurationContext(overrideConfiguration: Configuration): Context {
        return baseContext.createConfigurationContext(overrideConfiguration)
    }
}

/**
 * Safely opens the Android share sheet from any Context (Activity, ContextWrapper, or Application)
 * without ever crashing with AndroidRuntimeException or ActivityNotFoundException.
 */
fun safeShareText(
    context: Context,
    text: String,
    chooserTitle: String? = null
): Boolean {
    return try {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle)
        val activity: Activity? = context.findActivity()
        if (activity != null && !activity.isFinishing && !activity.isDestroyed) {
            activity.startActivity(chooser)
        } else {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.applicationContext.startActivity(chooser)
        }
        true
    } catch (_: Exception) {
        false
    }
}
