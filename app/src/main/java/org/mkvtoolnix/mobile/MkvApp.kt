package org.mkvtoolnix.mobile

import android.app.Application
import org.mkvtoolnix.mobile.engine.ToolEngine
import org.mkvtoolnix.mobile.job.JobManager

class MkvApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ToolEngine.initialize(this)
        JobManager.initialize(this)
    }
}
