package com.streamshere.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.core.app.ApplicationProvider
import com.streamshere.app.data.BillingStore
import com.streamshere.app.ui.BillingState
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.data.AppRole
import com.streamshere.app.data.CommunityRole
import com.streamshere.app.ui.screens.AppRolesScreen
import com.streamshere.app.ui.screens.CommunitiesScreen
import com.streamshere.app.ui.screens.CommunityDetailScreen
import com.streamshere.app.ui.screens.EditProfileScreen
import com.streamshere.app.ui.screens.ExploreScreen
import com.streamshere.app.ui.screens.HomeScreen
import com.streamshere.app.ui.screens.LiveScreen
import com.streamshere.app.ui.screens.LoginScreen
import com.streamshere.app.ui.screens.MessagesScreen
import com.streamshere.app.ui.screens.OnboardingScreen
import com.streamshere.app.ui.screens.ProfileScreen
import com.streamshere.app.ui.screens.RegisterScreen
import com.streamshere.app.ui.screens.BundleAdminScreen
import com.streamshere.app.ui.screens.CreatorSubscribersScreen
import com.streamshere.app.ui.screens.MySubscriptionsScreen
import com.streamshere.app.ui.screens.AppearanceScreen
import com.streamshere.app.ui.screens.LegalScreen
import com.streamshere.app.ui.screens.ShopScreen
import com.streamshere.app.ui.screens.NotificationsScreen
import com.streamshere.app.ui.screens.OffersScreen
import com.streamshere.app.ui.screens.HelpScreen
import com.streamshere.app.ui.screens.BroadcastScreen
import com.streamshere.app.ui.screens.PrivacyScreen
import com.streamshere.app.ui.screens.PulseScreen
import com.streamshere.app.ui.screens.SettingsScreen
import com.streamshere.app.ui.screens.VerifyScreen
import com.streamshere.app.ui.theme.Appearance
import com.streamshere.app.ui.theme.AppearanceMode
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

    private fun capture(name: String, content: @Composable () -> Unit) {
        // Activité neutre : MainActivity installe son propre contenu, ce qui faisait
        // réapparaître l'écran de connexion au lieu de l'écran capturé.
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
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
    fun onboarding() = capture("00-introduction") { OnboardingScreen(onFinish = {}) }

    @Test
    fun login() = capture("01-connexion") {
        LoginScreen(error = null, onSubmit = { _, _ -> }, onRegister = {}, onGuest = {})
    }

    @Test
    fun register() = capture("01b-inscription") {
        RegisterScreen(error = null, onSubmit = { _, _, _, _ -> }, onBack = {})
    }

    @Test
    fun verify() = capture("01c-verification") {
        VerifyScreen(
            email = "jean@example.com",
            demoCode = "482913",
            secondsLeft = 254,
            error = null,
            onVerify = { },
            onResend = { },
            onBack = { }
        )
    }

    @Test
    fun home() = capture("02-accueil") { HomeScreen(StreamShereState(), {}, {}, {}, {}, {}) }

    @Test
    fun explore() = capture("03-explorer") { ExploreScreen(StreamShereState(), {}) }

    @Test
    fun live() = capture("04-live") { LiveScreen(StreamShereState(), {}, {}, {}) }

    @Test
    fun messages() = capture("05-messages") { MessagesScreen(StreamShereState(), {}, {}) }

    @Test
    fun communities() = capture("06-communautes") {
        val state = StreamShereState().apply { createCommunity("Bêta testeur") }
        CommunitiesScreen(state, {}, {})
    }

    @Test
    fun communityDetail() = capture("10-communaute") {
        val state = StreamShereState().apply {
            createCommunity("Bêta testeur")
            val id = communities.first().id
            addCommunityMember(id, "Nora", "@nora")
            addCommunityMember(id, "Théo", "@theo")
            setCommunityRole(id, communities.first().members[1].id, CommunityRole.ADMIN)
            postToCommunity(id, "Premier direct demain 21 h, qui sera là ?")
        }
        CommunityDetailScreen(state, state.communities.first().id, {})
    }

    @Test
    fun appRoles() = capture("11-roles") {
        val state = StreamShereState().apply {
            createCommunity("Bêta testeur")
            val id = communities.first().id
            addCommunityMember(id, "Nora", "@nora")
            addCommunityMember(id, "Théo", "@theo")
            setAppRole("@nora", AppRole.ADMIN)
            setAppRole("@theo", AppRole.BETA_TESTER)
        }
        AppRolesScreen(state, {})
    }

    @Test
    fun profile() = capture("07-profil") { ProfileScreen(StreamShereState(), {}, {}, {}) }

    @Test
    fun editProfile() = capture("08-profil-edition") { EditProfileScreen(StreamShereState(), {}) }

    @Test
    fun shop() = capture("23-boutique") { ShopScreen({}, {}) }

    @Test
    fun legalIndex() = capture("24-conditions") {
        LegalScreen(documentId = null, onBack = {}, onOpenDocument = {})
    }

    @Test
    fun legalCgv() = capture("25-cgv") {
        LegalScreen(documentId = "cgv", onBack = {}, onOpenDocument = {})
    }

    @Test
    fun appearance() = capture("21-apparence") {
        AppearanceScreen(StreamShereState(), {})
    }

    @Test
    fun notifications() = capture("20-notifications") {
        val state = StreamShereState().apply {
            publish("Première publication", null)
            createCommunity("Les Rétros")
        }
        NotificationsScreen(state, {})
    }

    @Test
    fun settings() = capture("09-reglages") {
        SettingsScreen(StreamShereState(), {}, {}, null, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }

    private fun billing(): BillingState =
        BillingState(BillingStore(ApplicationProvider.getApplicationContext()), now = { 1_767_000_000_000 })

    @Test
    fun subscriptions() = capture("12-abonnements") {
        MySubscriptionsScreen(billing(), onBack = {}, onOpenOffers = {}, onOpenAdmin = {}, isFounder = true)
    }

    @Test
    fun offers() = capture("13-offres") {
        OffersScreen(billing = billing(), onBack = {})
    }

    @Test
    fun bundleAdmin() = capture("14-centre-controle") {
        BundleAdminScreen(billing = billing(), onBack = {})
    }

    @Test
    fun creatorSubscribers() = capture("15-abonnes-createur") {
        CreatorSubscribersScreen(billing = billing(), handle = "@joko74", onBack = {})
    }

    @Test
    fun privacy() = capture("16-confidentialite") { PrivacyScreen(onBack = {}) }

    @Test
    fun help() = capture("17-aide") { HelpScreen(onBack = {}) }

    @Test
    fun pulse() = capture("18-pulse") { PulseScreen(StreamShereState(), onBack = {}) }

    @Test
    fun broadcast() = capture("19-broadcast") { BroadcastScreen(StreamShereState(), onBack = {}) }
}
