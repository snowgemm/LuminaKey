package com.example

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.example.data.CuratedCommunityThemes
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.community.CommunityStats
import com.example.data.community.DownloadProgress
import com.example.data.community.SharedLook
import com.example.ui.community.CommunityActions
import com.example.ui.community.CommunityPageContent
import com.example.ui.community.PublishForm
import com.example.ui.theme.LuminaAppTheme
import com.example.ui.KeyboardLook
import com.example.ui.tokens
import com.example.ui.community.withShared
import com.example.viewmodel.CommunityState
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Chụp các màn Cộng đồng: ./gradlew :app:testDebugUnitTest -Pshots --tests com.example.CommunityShotTest */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp-notnight-xhdpi")
class CommunityShotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun states() = shoot("")

    @Test
    @Config(qualifiers = "w360dp-h900dp-night-xhdpi", fontScale = 1.3f)
    fun darkBigFont() = shoot("_dark13")

    private fun shoot(suffix: String) {
        val items = CuratedCommunityThemes.featured.take(3).mapIndexed { i, t ->
            SharedLook(
                t.copy(id = "u$i", authorUid = "other", authorName = "Lan", name = listOf("Biển sớm", "Phố đêm", "Lúa chín")[i], description = "Ảnh mình chụp ở quê", likesCount = 3, downloadsCount = 12),
                photoBytes = 614400, photoParts = 6, sizeBytes = 618000
            )
        }
        val full = CommunityState(items, CommunityStats(users = 128, activeToday = 31, downloads = 402, sharedBytes = 9_400_000))
        val builtIn = CuratedCommunityThemes.featured.drop(3).map { SharedLook(it) }
        val shot = mutableStateOf<Pair<CommunityState, String?>>(full to null)
        val configured = mutableStateOf(true)
        val publishing = mutableStateOf<Boolean?>(null)
        rule.setContent {
            LuminaAppTheme(KeyboardSettings(), GboardFeaturePrefs(), dark = isSystemInDarkTheme()) {
                Column(Modifier.fillMaxSize().background(androidx.compose.material3.MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
                    val form = publishing.value
                    if (form != null) PublishForm(form) { _, _, _ -> }
                    else CommunityPageContent(
                        configured.value, true, "me", shot.value.first, builtIn, shot.value.second,
                        { KeyboardLook(KeyboardSettings(), GboardFeaturePrefs()).withShared(it).tokens(false) },
                        CommunityActions({}, { _, _ -> })
                    )
                }
            }
        }
        val dir = File(System.getenv("SHOTS_DIR") ?: "shots").apply { mkdirs() }
        fun save(name: String) {
            rule.waitForIdle()
            File(dir, "$name$suffix.png").outputStream().use { screenshot(rule.activity).compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        save("1_list")
        shot.value = full to "u0"
        save("2_detail")
        publishing.value = true
        save("3_publishing")
        publishing.value = null
        shot.value = full.copy(downloading = "u0", progress = DownloadProgress(307200, 614400)) to "u0"
        save("4_downloading")
        shot.value = full.copy(downloading = "u0", progress = DownloadProgress(307200, 614400, waiting = true)) to "u0"
        save("5_waiting")
        shot.value = CommunityState(offline = true) to null
        save("6_offline")
        configured.value = false
        save("7_not_configured")
    }
}
