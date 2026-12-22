// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile

import org.junit.Assert.assertEquals
import org.junit.Test
import org.mkvforge.mobile.engine.ToolEngine

class ToolEngineTest {

    @Test
    fun ffmpegRunsDirectlyFirstBecauseItIsStatic() {
        assertEquals(listOf(false, true), ToolEngine.ffmpegAttemptOrder(true))
    }

    @Test
    fun ffmpegRunsDirectlyWhenLinkerUnavailable() {
        assertEquals(listOf(false), ToolEngine.ffmpegAttemptOrder(false))
    }
}