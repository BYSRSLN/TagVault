package com.tagvault.ui.settings

import android.content.Context

/** 联网更新偏好设置（与 HomeViewModel 共享） */
object NetworkPrefs {
    private const val PREFS_NAME = "tagvault_network"
    private const val KEY_ENABLED = "network_enabled"

    fun isEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
    }
}
