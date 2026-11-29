package com.streamshere.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.screens.CommunitiesScreen
import com.streamshere.app.ui.screens.ExploreScreen
import com.streamshere.app.ui.screens.HomeScreen
import com.streamshere.app.ui.screens.LiveScreen
import com.streamshere.app.ui.screens.LoginScreen
import com.streamshere.app.ui.screens.MessagesScreen
import com.streamshere.app.ui.screens.ProfileScreen
import com.streamshere.app.ui.theme.StreamShereTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    private val output = File("build/screenshots").apply { mkdirs() }

    private fun capture(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.setContent { StreamShereTheme { content() } }
        shadowOf(Looper.getMainLooper()).idle()

        val width = 822
        val height = 1782
        val view: View = activity.window.decorView
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, width, height)
        shadowOf(Looper.getMainLooper()).idle()

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.BLACK)
        view.draw(canvas)
        FileOutputStream(File(output, "$name.png")).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    @Test
    fun login() = capture("01-connexion") { LoginScreen(onLogin = {}) }

    @Test
    fun home() = capture("02-accueil") { HomeScreen(StreamShereState(), {}, {}, {}, {}) }

    @Test
    fun explore() = capture("03-explorer") { ExploreScreen(StreamShereState(), {}) }

    @Test
    fun live() = capture("04-live") { LiveScreen(StreamShereState(), {}, {}) }

    @Test
    fun messages() = capture("05-messages") { MessagesScreen(StreamShereState(), {}, {}) }

    @Test
    fun communities() = capture("06-communautes") { CommunitiesScreen(StreamShereState(), {}) }

    @Test
    fun profile() = capture("07-profil") { ProfileScreen(StreamShereState(), {}, {}) }
}
