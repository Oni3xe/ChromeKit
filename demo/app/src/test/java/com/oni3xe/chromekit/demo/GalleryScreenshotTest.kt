package com.oni3xe.chromekit.demo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.theme.ChromekitThemes
import com.oni3xe.chromekit.theme.CybrTheme
import com.oni3xe.chromekit.theme.CybrTokens
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the button gallery (every variant x size x state) over the backdrop. PNGs go to
 * `demo/screenshots/` (or -Dchromekit.shots=DIR). Also asserts each section renders its labels.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h2200dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class GalleryScreenshotTest {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterRoborazziActivity()).around(rule)

    private fun out(name: String): File {
        val dir = File(System.getProperty("chromekit.shots") ?: "screenshots")
        dir.mkdirs()
        return File(dir, name)
    }

    private fun shot(tokens: CybrTokens, name: String, content: @Composable () -> Unit) {
        rule.setContent {
            CybrTheme(tokens) {
                Box(Modifier.wrapContentHeight().testTag("shot")) {
                    GalleryBackdrop()
                    Column(Modifier.padding(vertical = 12.dp)) { content() }
                }
            }
        }
        rule.waitForIdle()
        val f = out(name)
        rule.onNodeWithTag("shot").captureRoboImage(f, RoborazziOptions(taskType = RoborazziTaskType.Record))
        assertTrue("missing $f", f.isFile && f.length() > 0)
    }

    @Test fun galleryDefault() = shot(ChromekitThemes.default.tokens, "gallery-${ChromekitThemes.default.id}.png") { ButtonGallery() }

    @Test fun galleryBlue() = shot(ChromekitThemes.byId("blue").tokens, "gallery-blue.png") { ButtonGallery() }

    @Test fun galleryGlass() = shot(ChromekitThemes.default.glassTokens, "gallery-${ChromekitThemes.default.id}-glass.png") { ButtonGallery() }

    private fun section(i: Int) {
        val (style, note) = VariantNotes[i]
        shot(ChromekitThemes.default.tokens, "variant-${i + 1}-${style.name.lowercase()}.png") {
            Column(Modifier.padding(horizontal = 12.dp)) { VariantSection(i + 1, style, note) }
        }
        rule.onNodeWithText("%02d // %s".format(i + 1, style.name.uppercase())).assertExists()
    }

    @Test fun chamfer() = section(0)
    @Test fun neon() = section(1)
    @Test fun bracket() = section(2)
    @Test fun terminal() = section(3)
    @Test fun glass() = section(4)

    @Test fun icon() = shot(ChromekitThemes.default.tokens, "variant-6-icon.png") { Column(Modifier.padding(horizontal = 12.dp)) { IconSection(6) } }

    @Test fun segmented() {
        shot(ChromekitThemes.default.tokens, "variant-7-segmented.png") { Column(Modifier.padding(horizontal = 12.dp)) { SegmentedSection(7) } }
        rule.onAllNodesWithText("WEEK").assertCountEquals(2)
    }
}

@OptIn(ExperimentalRoborazziApi::class)
private class RegisterRoborazziActivity : TestRule {
    override fun apply(base: Statement, description: org.junit.runner.Description): Statement = object : Statement() {
        override fun evaluate() {
            registerRoborazziActivityToRobolectricIfNeeded()
            base.evaluate()
        }
    }
}
