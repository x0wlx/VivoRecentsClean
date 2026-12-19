package io.github.x0wlx.vivorecentsclean

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences

object Prefs {
    const val PREFS_NAME = "vivo_recents_clean_prefs"
    const val KEY_HIDE_ARROW = "hide_label_arrow"
    const val KEY_HIDE_CLEAR_ALL = "hide_clear_all"

    const val DEFAULT_HIDE_ARROW = true
    const val DEFAULT_HIDE_CLEAR_ALL = true

    data class PrefsResult(
        val prefs: SharedPreferences,
        val worldReadable: Boolean
    )

    @Suppress("DEPRECATION")
    @SuppressLint("WorldReadableFiles")
    fun open(context: Context): PrefsResult {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_WORLD_READABLE)
            PrefsResult(prefs, true)
        } catch (_: SecurityException) {
            // 模块尚未在 LSPosed 激活时回退到 MODE_PRIVATE，防止界面崩溃
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            PrefsResult(prefs, false)
        }
    }
}
