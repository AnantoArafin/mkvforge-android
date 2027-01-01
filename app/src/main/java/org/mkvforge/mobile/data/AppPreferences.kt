// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.mkvforge.mobile.model.RecentFile
import org.mkvforge.mobile.model.ThemeMode
import org.mkvforge.mobile.model.ThemePalette

class AppPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("mkv_prefs", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.System.name) ?: ThemeMode.System.name) }
            .getOrDefault(ThemeMode.System)
        set(value) = prefs.edit().putString(KEY_THEME, value.name).apply()

    var palette: ThemePalette
        get() = runCatching { ThemePalette.valueOf(prefs.getString(KEY_PALETTE, ThemePalette.Slate.name) ?: ThemePalette.Slate.name) }
            .getOrDefault(ThemePalette.Slate)
        set(value) = prefs.edit().putString(KEY_PALETTE, value.name).apply()

    /** Material You colors from the Android wallpaper. */
    var dynamicColor: Boolean
        get() = prefs.getBoolean(KEY_DYNAMIC_COLOR, false)
        set(value) = prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, value).apply()

    /** Lite mode: less visual effects and simpler animations. */
    var liteMode: Boolean
        get() = prefs.getBoolean(KEY_LITE_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_LITE_MODE, value).apply()

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, value).apply()

    var autoCheckAppUpdates: Boolean
        get() = prefs.getBoolean(KEY_AUTO_APP_UPDATES, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_APP_UPDATES, value).apply()

    /** Package name of the preferred external APK installer, or null for the system installer. */
    var preferredInstallerPackage: String?
        get() = prefs.getString(KEY_PREFERRED_INSTALLER, null)
        set(value) = prefs.edit().putString(KEY_PREFERRED_INSTALLER, value).apply()

    var lastNotifiedAppVersion: String?
        get() = prefs.getString(KEY_LAST_NOTIFIED_APP_VERSION, null)
        set(value) = prefs.edit().putString(KEY_LAST_NOTIFIED_APP_VERSION, value).apply()

    /** Use the chosen output folder for every export without asking again. */
    var defaultFolderEnabled: Boolean
        get() = prefs.getBoolean(KEY_DEFAULT_FOLDER, true)
        set(value) = prefs.edit().putBoolean(KEY_DEFAULT_FOLDER, value).apply()

    /** Chosen output folder path. Old content:// tree values are ignored. */
    var destinationPath: String?
        get() = prefs.getString(KEY_TREE_URI, null)?.takeIf { !it.startsWith("content://") }
        set(value) = prefs.edit().putString(KEY_TREE_URI, value).apply()

    var destinationLabel: String?
        get() = prefs.getString(KEY_TREE_LABEL, null)
        set(value) = prefs.edit().putString(KEY_TREE_LABEL, value).apply()

    var developerMode: Boolean
        get() = prefs.getBoolean(KEY_DEVELOPER_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_DEVELOPER_MODE, value).apply()

    var lastNotifiedCoreVersion: String?
        get() = prefs.getString(KEY_LAST_CORE_NOTIFIED, null)
        set(value) = prefs.edit().putString(KEY_LAST_CORE_NOTIFIED, value).apply()

    var lastNotifiedFfmpegVersion: String?
        get() = prefs.getString(KEY_LAST_FFMPEG_NOTIFIED, null)
        set(value) = prefs.edit().putString(KEY_LAST_FFMPEG_NOTIFIED, value).apply()

    var notificationPromptShown: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATION_PROMPT, false)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFICATION_PROMPT, value).apply()

    /** The file last opened in Inspect, so a restarted app can load it again. */
    var lastFilePath: String?
        get() = prefs.getString(KEY_LAST_FILE_PATH, null)
        set(value) = prefs.edit().putString(KEY_LAST_FILE_PATH, value).apply()

    var lastFileName: String?
        get() = prefs.getString(KEY_LAST_FILE_NAME, null)
        set(value) = prefs.edit().putString(KEY_LAST_FILE_NAME, value).apply()

    /** Folder of the last file picked for import, so the picker opens there next time. */
    var lastImportFolder: String?
        get() = prefs.getString(KEY_LAST_IMPORT_FOLDER, null)
        set(value) = prefs.edit().putString(KEY_LAST_IMPORT_FOLDER, value).apply()

    fun clearLastFile() {
        prefs.edit().remove(KEY_LAST_FILE_PATH).remove(KEY_LAST_FILE_NAME).apply()
    }

    fun setDestination(uri: String, label: String) {
        prefs.edit().putString(KEY_TREE_URI, uri).putString(KEY_TREE_LABEL, label).apply()
    }

    fun getRecents(): List<RecentFile> {
        val raw = prefs.getString(KEY_RECENTS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                RecentFile(
                    name = obj.optString("name"),
                    path = obj.optString("path"),
                    sizeBytes = obj.optLong("sizeBytes"),
                    durationMs = if (obj.has("durationMs") && !obj.isNull("durationMs")) obj.optLong("durationMs") else null,
                    trackCount = obj.optInt("trackCount"),
                    containerType = obj.optString("containerType"),
                    lastUsedMillis = obj.optLong("lastUsedMillis"),
                    lastAction = obj.optString("lastAction"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addRecent(file: RecentFile): List<RecentFile> {
        val updated = (listOf(file) + getRecents().filterNot { it.path == file.path }).take(MAX_RECENTS)
        saveRecents(updated)
        return updated
    }

    fun removeRecent(path: String): List<RecentFile> {
        val updated = getRecents().filterNot { it.path == path }
        saveRecents(updated)
        return updated
    }

    fun clearRecents(): List<RecentFile> {
        prefs.edit().remove(KEY_RECENTS).apply()
        return emptyList()
    }

    private fun saveRecents(list: List<RecentFile>) {
        val array = JSONArray()
        for (item in list) {
            array.put(JSONObject().apply {
                put("name", item.name)
                put("path", item.path)
                put("sizeBytes", item.sizeBytes)
                put("durationMs", item.durationMs ?: JSONObject.NULL)
                put("trackCount", item.trackCount)
                put("containerType", item.containerType)
                put("lastUsedMillis", item.lastUsedMillis)
                put("lastAction", item.lastAction)
            })
        }
        prefs.edit().putString(KEY_RECENTS, array.toString()).apply()
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_PALETTE = "theme_palette"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_LITE_MODE = "lite_mode"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_AUTO_APP_UPDATES = "auto_app_updates"
        private const val KEY_PREFERRED_INSTALLER = "preferred_installer_package"
        private const val KEY_LAST_NOTIFIED_APP_VERSION = "last_notified_app_version"
        private const val KEY_DEFAULT_FOLDER = "default_folder_enabled"
        private const val KEY_TREE_URI = "destination_tree_uri"
        private const val KEY_TREE_LABEL = "destination_tree_label"
        private const val KEY_RECENTS = "recent_files"
        private const val KEY_DEVELOPER_MODE = "developer_mode"
        private const val KEY_LAST_CORE_NOTIFIED = "last_core_notified_version"
        private const val KEY_LAST_FFMPEG_NOTIFIED = "last_ffmpeg_notified_version"
        private const val KEY_NOTIFICATION_PROMPT = "notification_prompt_shown"
        private const val KEY_LAST_FILE_PATH = "last_file_path"
        private const val KEY_LAST_FILE_NAME = "last_file_name"
        private const val KEY_LAST_IMPORT_FOLDER = "last_import_folder"
        private const val MAX_RECENTS = 8
    }
}
