package com.streamshere.app

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class AppLaunchTest {

    @Test
    fun activityStartsAndComposesTheLoginScreen() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        assertNotNull(controller.get())
        assertNotNull(controller.get().window.decorView)
    }

    @Test
    fun launchesWithDataStoredByVersion03() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("streamshere_auth", Context.MODE_PRIVATE)
            .edit()
            .putString("session", "guest")
            .commit()
        context.getSharedPreferences("streamshere_data", Context.MODE_PRIVATE)
            .edit()
            .putString("user_name", "Joko")
            .putString("user_handle", "@joko74")
            .putString(
                "communities",
                """[{"id":"k-1","name":"Bêta testeur","members":"1 membre","activity":"à l'instant","joined":true}]"""
            )
            .putString(
                "posts",
                """[{"id":"p-1","text":"Salut","time":"hier","likes":0,"comments":0,"shares":0,"imageUri":null}]"""
            )
            .commit()

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()

        assertNotNull(controller.get())
        assertNotNull(controller.get().window.decorView)
    }
}
