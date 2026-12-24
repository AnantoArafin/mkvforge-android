// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile

import android.app.Application
import org.mkvforge.mobile.engine.ToolEngine
import org.mkvforge.mobile.job.JobManager
import org.mkvforge.mobile.log.CrashLogger

class MkvApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLogger.install(this)
        ToolEngine.initialize(this)
        JobManager.initialize(this)
    }
}
