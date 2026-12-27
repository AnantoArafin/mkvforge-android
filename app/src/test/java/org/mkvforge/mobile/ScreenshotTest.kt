// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mkvforge.mobile.engine.EngineStatus
import org.mkvforge.mobile.model.ThemeMode
import org.mkvforge.mobile.ui.AppViewModel
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w390dp-h867dp-xxhdpi", application = TestApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    @Config(qualifiers = "w411dp-h891dp-xxhdpi")
    fun captureHome() {
        rule.waitForIdle()
        val viewModel = viewModel()
        val deadline = System.currentTimeMillis() + 5_000
        while (!viewModel.engine.value.checked && System.currentTimeMillis() < deadline) {
            Thread.sleep(50)
        }
        // Stable sample data for the README screenshots.
        setState(viewModel, "_themeMode", ThemeMode.Light)
        setState(
            viewModel,
            "_engine",
            EngineStatus(
                checked = true,
                ready = true,
                tools = mapOf(
                    "mkvmerge" to "mkvmerge v104.0",
                    "mkvinfo" to "mkvinfo v104.0",
                    "mkvextract" to "mkvextract v104.0",
                    "mkvpropedit" to "mkvpropedit v104.0",
                ),
                ffmpegReady = true,
                ffmpegVersion = "ffmpeg version 9.1",
                mediaInfoVersion = "25.09",
            ),
        )
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(8_500)
        rule.waitForIdle()
        save("home")
    }

    @Test
    fun captureMainTabs() {
        rule.waitForIdle()
        setState(viewModel(), "_themeMode", ThemeMode.Light)
        rule.waitForIdle()

        rule.onNodeWithContentDescription("Lab").performClick()
        rule.waitForIdle()
        save("lab")

        rule.onNodeWithContentDescription("Inspect").performClick()
        rule.waitForIdle()
        save("inspect")

        rule.onNodeWithContentDescription("Settings").performClick()
        rule.waitForIdle()
        save("settings")
    }

    private fun viewModel(): AppViewModel {
        val field = MainActivity::class.java.getDeclaredField("viewModel\$delegate")
        field.isAccessible = true
        return (field.get(rule.activity) as Lazy<*>).value as AppViewModel
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> setState(viewModel: AppViewModel, fieldName: String, value: T) {
        val field = AppViewModel::class.java.getDeclaredField(fieldName)
        field.isAccessible = true
        (field.get(viewModel) as MutableStateFlow<T>).value = value
    }

    private fun save(name: String) {
        val view = rule.activity.window.decorView
        val width = view.width.takeIf { it > 0 } ?: 1080
        val height = view.height.takeIf { it > 0 } ?: 2400
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("../docs/images")
        dir.mkdirs()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
