// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mkvforge.mobile.log.CrashLogger
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = TestApp::class)
class CrashLoggerTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun crashIsSavedAndShownOnNextStart() {
        CrashLogger.clear(context)
        CrashLogger.saveCrash(context, "main", IllegalStateException("boom"))
        val text = CrashLogger.pendingCrash(context)
        assertTrue(text != null && text.contains("IllegalStateException: boom"))
        assertTrue(text!!.contains("Thread: main"))
        CrashLogger.clear(context)
        assertNull(CrashLogger.pendingCrash(context))
    }

    @Test
    fun noCrashReturnsNull() {
        CrashLogger.clear(context)
        assertNull(CrashLogger.pendingCrash(context))
    }
}
