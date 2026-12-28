// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.updates

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.core.content.FileProvider
import android.net.Uri
import android.os.Build
import android.provider.Settings
import org.mkvforge.mobile.BuildConfig
import org.mkvforge.mobile.log.AppLog
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Downloads, caches and installs the update APK inside the app. The APK is kept in the app's
 * private cache folder until it is installed, so the user does not download it again after a
 * cancelled install or an app restart.
 */
object AppUpdateInstaller {

    const val EXTRA_APK_PATH = "org.mkvforge.mobile.extra.APK_PATH"
    const val ACTION_INSTALL_STATUS = "org.mkvforge.mobile.action.APP_UPDATE_INSTALL_STATUS"
    private const val CACHE_FOLDER = "app-updates"

    private fun cacheDir(context: Context): File =
        File(context.applicationContext.cacheDir, CACHE_FOLDER).apply { mkdirs() }

    private fun apkFile(context: Context, version: String): File =
        File(cacheDir(context), "MKVForge-v$version.apk")

    /** True when Android allows this app to open the package installer. */
    fun hasInstallPermission(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    /** Opens the "Install unknown apps" page for this app. Returns false when no page opens. */
    fun openInstallPermission(context: Context): Boolean {
        val app = context.applicationContext
        val uri = Uri.parse("package:${app.packageName}")
        val direct = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, uri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { app.startActivity(direct) }.isSuccess) return true
        return runCatching { app.startActivity(fallback) }.isSuccess
    }

    /** Returns a complete cached APK for this version, or null when there is none. */
    fun cachedApk(context: Context, version: String, expectedSize: Long? = null): File? {
        val file = apkFile(context, version)
        if (!file.isFile || file.length() <= 0L) return null
        if (expectedSize != null && expectedSize > 0L && file.length() != expectedSize) {
            file.delete()
            return null
        }
        return file
    }

    /**
     * Downloads the release APK and checks its size and SHA-256 when GitHub gives them.
     * The file is written to a .part name first and renamed only after the checks pass.
     */
    fun download(context: Context, release: AppRelease, onProgress: (Int) -> Unit): File {
        val urlText = release.apkUrl ?: error("This release has no APK download link.")
        val dir = cacheDir(context)
        val target = apkFile(context, release.version)
        val part = File(dir, target.name + ".part")
        part.delete()
        val digest = release.apkSha256?.let { MessageDigest.getInstance("SHA-256") }
        val connection = (URL(urlText).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "MKVForge-Android")
            setRequestProperty("Accept", "application/octet-stream")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("The update server answered with HTTP $code.")
            val total = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSize ?: -1L
            var written = 0L
            var lastPercent = -1
            connection.inputStream.use { input ->
                part.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        digest?.update(buffer, 0, read)
                        written += read
                        if (total > 0L) {
                            val percent = ((written * 100L) / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                    output.fd.sync()
                }
            }
            if (release.apkSize != null && release.apkSize > 0L && written != release.apkSize) {
                error("The update file size does not match the release.")
            }
            if (digest != null) {
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actual.equals(release.apkSha256, ignoreCase = true)) {
                    error("The update file checksum does not match the release.")
                }
            }
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            // Keep one cached update only.
            dir.listFiles()?.forEach { file ->
                if (file.absolutePath != target.absolutePath &&
                    (file.name.endsWith(".apk") || file.name.endsWith(".part"))
                ) {
                    file.delete()
                }
            }
            onProgress(100)
            return target
        } catch (e: Exception) {
            part.delete()
            throw e
        } finally {
            connection.disconnect()
        }
    }

    /** Checks that the APK is this app and has the version from the release. */
    @Suppress("DEPRECATION")
    fun verifyApk(context: Context, apk: File, release: AppRelease) {
        val info = context.packageManager.getPackageArchiveInfo(apk.absolutePath, 0)
            ?: error("The downloaded file is not a valid app package.")
        if (info.packageName != context.packageName) {
            error("The downloaded update is a different app.")
        }
        val nameVersion = AppUpdateChecker.parseVersion(info.versionName.orEmpty())
        val expected = AppUpdateChecker.parseVersion(release.version)
        if (nameVersion == null || nameVersion != expected) {
            error("The downloaded update has an unexpected version (${info.versionName}).")
        }
    }

    /**
     * Opens the APK with an external installer app. When [installerPackage] is null, Android
     * shows the chooser so the user can pick any installed installer, including Shizuku or
     * Dhizuku based ones. Returns true when an activity was started.
     */
    fun installExternal(context: Context, apk: File, installerPackage: String? = null): Boolean {
        val app = context.applicationContext
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (installerPackage != null) setPackage(installerPackage)
        }
        return runCatching { app.startActivity(intent) }.isSuccess
    }

    /** True when the Shizuku app is installed. */
    fun isShizukuInstalled(context: Context): Boolean =
        runCatching { context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0) }.isSuccess

    /** True when the Dhizuku app is installed. */
    fun isDhizukuInstalled(context: Context): Boolean =
        runCatching { context.packageManager.getPackageInfo("com.rosan.dhizuku", 0) }.isSuccess

    /** Lists installed apps that can install APK files. */
    fun availableInstallers(context: Context): List<Pair<String, String>> {
        val app = context.applicationContext
        val probe = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
            setDataAndType(Uri.parse("content://dummy"), "application/vnd.android.package-archive")
        }
        val resolved = app.packageManager.queryIntentActivities(probe, 0)
        return resolved.mapNotNull { info ->
            val label = info.loadLabel(app.packageManager).toString()
            val pkg = info.activityInfo.packageName
            if (pkg == app.packageName) null else pkg to label
        }.distinctBy { it.first }.sortedBy { it.second }
    }

    /** Starts the Android package installer for the APK. */
    fun install(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setSize(apk.length())
        }
        val sessionId = installer.createSession(params)
        val session = installer.openSession(sessionId)
        var committed = false
        try {
            apk.inputStream().use { input ->
                session.openWrite("base.apk", 0, apk.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            val statusIntent = Intent(context, AppUpdateInstallReceiver::class.java)
                .setAction(ACTION_INSTALL_STATUS)
                .putExtra(EXTRA_APK_PATH, apk.absolutePath)
            val pending = PendingIntent.getBroadcast(
                context,
                sessionId,
                statusIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            session.commit(pending.intentSender)
            committed = true
        } finally {
            runCatching { session.close() }
            if (!committed) runCatching { session.abandon() }
        }
    }
}

/** Gets the install status from Android and opens the install confirmation screen. */
class AppUpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm: Intent? = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                val launch = confirm?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { if (launch != null) context.startActivity(launch) }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                AppLog.log("Updates", "App update installed")
                intent.getStringExtra(AppUpdateInstaller.EXTRA_APK_PATH)?.let { path ->
                    runCatching { File(path).delete() }
                }
            }
            else -> {
                val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "status $status"
                AppLog.log("Updates", "App update install failed: $message")
            }
        }
    }
}
