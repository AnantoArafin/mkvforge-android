// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile

import android.app.Application
import org.mkvforge.mobile.engine.ToolEngine
import org.mkvforge.mobile.job.JobManager
import java.io.File

class TestApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val dir = File(System.getProperty("java.io.tmpdir"), "mkvforge-native")
        dir.mkdirs()
        listOf("mkvmerge", "mkvinfo", "mkvextract", "mkvpropedit", "ffmpeg").forEach { name ->
            val file = File(dir, "lib$name.so")
            file.writeText("#!/bin/sh\necho \"$name v104.0\"\n")
            file.setExecutable(true)
        }
        applicationInfo.nativeLibraryDir = dir.absolutePath
        runCatching {
            val field = android.os.Build::class.java.getField("SUPPORTED_ABIS")
            field.isAccessible = true
            field.set(null, arrayOf("arm64-v8a"))
        }
        ToolEngine.initialize(this)
        JobManager.initialize(this)
    }
}