package com.streamshere.app

import com.streamshere.app.data.AppRole
import com.streamshere.app.data.CommunityRole
import com.streamshere.app.billing.Shop
import com.streamshere.app.billing.ShopPurchase
import com.streamshere.app.billing.ShopStatus
import com.streamshere.app.data.MemoryStore
import com.streamshere.app.data.NotificationKind
import com.streamshere.app.ui.theme.Appearance
import com.streamshere.app.ui.theme.AppearanceMode
import com.streamshere.app.ui.theme.TextScale
import com.streamshere.app.ui.StreamShereState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamShereStateTest {

    @Test
    fun publishUpdateThenDeletePost() {
        val store = MemoryStore()
        val state = StreamShereState(store)

        state.publish("Premier message", null)
        assertEquals(1, state.posts.size)
        assertEquals("Premier message", state.posts.first().text)
        assertEquals(1, store.posts().size)

        val id = state.posts.first().id
        state.updatePost(id, "Message corrigé")
        assertEquals("Message corrigé", state.posts.first().text)
        assertEquals("Message corrigé", store.posts().first().text)

        state.updatePost(id, "   ")
        assertEquals("Message corrigé", state.posts.first().text)

        state.deletePost(id)
        assertTrue(state.posts.isEmpty())
        assertTrue(store.posts().isEmpty())
    }

    @Test
    fun la_boutique_est_en_vitrine_et_aucun_plan_n_est_achetable() {
        assertFalse(ShopStatus.OPENING_SOON.canPurchase)
        assertTrue(Shop.plans().none { it.available })
        assertTrue(Shop.creatorTiers().none { it.available })
    }

    @Test
    fun un_achat_est_refuse_tant_que_la_boutique_n_est_pas_ouverte() {
        val outcome = Shop.purchase("premium")
        assertTrue(outcome is ShopPurchase.Refused)
        assertTrue((outcome as ShopPurchase.Refused).reason.contains("Ouverture prochaine"))
    }

    @Test
    fun les_tarifs_de_la_boutique_viennent_du_catalogue() {
        val premium = Shop.plans().first { it.id == "premium" }
        assertEquals("5,99 € / mois TTC", premium.monthly)
        assertEquals("59,99 € / an TTC", premium.yearly)

        val free = Shop.plans().first { it.id == "free" }
        assertEquals("Inclus", free.monthly)

        assertEquals(3, Shop.creatorTiers().size)
        assertEquals("2,99 € / mois TTC", Shop.creatorTiers().first().monthly)
    }

    @Test
    fun le_theme_choisi_survit_au_redemarrage() {
        val store = MemoryStore()
        val state = StreamShereState(store)
        try {
            state.applyAppearance(AppearanceMode.LIGHT)
            assertEquals(AppearanceMode.LIGHT, Appearance.mode)
            assertEquals(AppearanceMode.LIGHT, StreamShereState(store).appearance)

            state.applyAppearance(AppearanceMode.AMOLED)
            assertEquals(AppearanceMode.AMOLED, StreamShereState(store).appearance)

            state.applyAppearance(AppearanceMode.DARK)
            assertEquals(AppearanceMode.DARK, StreamShereState(store).appearance)
        } finally {
            state.applyAppearance(AppearanceMode.DARK)
        }
    }

    @Test
    fun la_taille_du_texte_survit_au_redemarrage() {
        val store = MemoryStore()
        val state = StreamShereState(store)
        try {
            state.applyTextScale(TextScale.XLARGE)
            assertEquals(1.3f, Appearance.textScale.factor)
            assertEquals(TextScale.XLARGE, StreamShereState(store).textScale)

            state.applyTextScale(TextScale.NORMAL)
            assertEquals(TextScale.NORMAL, StreamShereState(store).textScale)
        } finally {
            state.applyTextScale(TextScale.NORMAL)
        }
    }

    @Test
    fun un_seul_theme_est_actif_a_la_fois() {
        val store = MemoryStore()
        val state = StreamShereState(store)
        try {
            state.applyAppearance(AppearanceMode.AMOLED)
            state.applyAppearance(AppearanceMode.LIGHT)
            assertFalse(store.flag("theme_amoled", false))
            assertTrue(store.flag("theme_light", false))
        } finally {
            state.applyAppearance(AppearanceMode.DARK)
        }
    }

    @Test
    fun une_action_locale_cree_une_notification_non_lue() {
        val state = StreamShereState(MemoryStore())
        state.publish("Bonjour", null)

        assertEquals(1, state.notifications.size)
        assertEquals(NotificationKind.POSTS, state.notifications.first().kind)
        assertEquals(1, state.unreadNotifications)

        state.markNotificationsRead()
        assertEquals(0, state.unreadNotifications)
        assertTrue(state.notifications.first().read)
    }

    @Test
    fun les_notifications_sont_conservees_dans_le_stockage() {
        val store = MemoryStore()
        val state = StreamShereState(store)
        state.createCommunity("Les Rétros")
        assertEquals(1, store.notifications().size)
        assertEquals("COMMUNITIES", store.notifications().first().kind)
    }

    @Test
    fun couper_une_categorie_bloque_ses_notifications() {
        val state = StreamShereState(MemoryStore())
        state.setNotificationPref(NotificationKind.POSTS, false)
        state.publish("Silence", null)
        assertTrue(state.notifications.isEmpty())

        state.setNotificationPref(NotificationKind.POSTS, true)
        state.publish("Visible", null)
        assertEquals(1, state.notifications.size)
    }

    @Test
    fun couper_les_notifications_globalement_bloque_tout() {
        val state = StreamShereState(MemoryStore())
        state.applyNotifications(false)
        state.publish("Rien", null)
        state.createCommunity("Rien non plus")
        assertTrue(state.notifications.isEmpty())
    }

    @Test
    fun vider_le_centre_efface_les_notifications() {
        val state = StreamShereState(MemoryStore())
        state.publish("Un", null)
        state.publish("Deux", null)
        state.clearNotifications()
        assertTrue(state.notifications.isEmpty())
        assertTrue(state.store.notifications().isEmpty())
    }

    @Test
    fun le_nom_et_l_image_d_une_communaute_se_modifient() {
        val store = MemoryStore()
        val state = StreamShereState(store)
        state.createCommunity("Ancien nom", "Description")
        val id = state.communities.first().id

        assertTrue(state.updateCommunity(id, "  Nouveau nom  ", "Texte", "/data/logo.jpg"))
        val updated = state.communities.first()
        assertEquals("Nouveau nom", updated.name)
        assertEquals("/data/logo.jpg", updated.imagePath)
        assertEquals("Nouveau nom", store.communities().first().name)
        assertEquals("/data/logo.jpg", store.communities().first().imagePath)
    }

    @Test
    fun un_nom_vide_conserve_l_ancien() {
        val state = StreamShereState(MemoryStore())
        state.createCommunity("Les Rétros")
        val id = state.communities.first().id
        assertTrue(state.updateCommunity(id, "   ", "desc", ""))
        assertEquals("Les Rétros", state.communities.first().name)
    }

    @Test
    fun un_membre_ne_renomme_pas_la_communaute() {
        val state = StreamShereState(MemoryStore())
        state.createCommunity("Les Rétros")
        val id = state.communities.first().id
        state.addCommunityMember(id, "Nora", "@nora")
        val owner = state.handle
        state.handle = "@nora"
        assertFalse(state.updateCommunity(id, "Pirate", "", ""))
        assertEquals("Les Rétros", state.communities.first().name)
        state.handle = owner
    }

    @Test
    fun un_commentaire_est_conserve_avec_son_auteur() {
        val store = MemoryStore()
        val state = StreamShereState(store)
        state.publish("Un post", null)
        val postId = state.posts.first().id

        state.addPostComment(postId, "  Premier commentaire  ")
        state.addPostComment(postId, "Deuxième")

        val comments = state.commentsFor(postId)
        assertEquals(2, comments.size)
        assertEquals("Premier commentaire", comments.first().text)
        assertEquals(state.handle, comments.first().authorHandle)
        assertEquals(2, state.posts.first().comments)
        assertEquals(2, store.postComments()[postId]?.size)
    }

    @Test
    fun un_commentaire_vide_est_ignore() {
        val state = StreamShereState(MemoryStore())
        state.publish("Un post", null)
        state.addPostComment(state.posts.first().id, "   ")
        assertTrue(state.commentsFor(state.posts.first().id).isEmpty())
    }

    @Test
    fun la_description_d_une_communaute_se_definit_a_la_creation() {
        val state = StreamShereState(MemoryStore())
        state.createCommunity("Les Rétros", "  On parle de vieux jeux.  ")
        assertEquals("On parle de vieux jeux.", state.communities.first().description)
    }

    @Test
    fun une_description_vide_garde_un_texte_par_defaut() {
        val state = StreamShereState(MemoryStore())
        state.createCommunity("Sans description", "   ")
        assertTrue(state.communities.first().description.startsWith("Communauté créée par"))
    }

    @Test
    fun la_description_se_modifie_apres_creation_par_le_fondateur() {
        val store = MemoryStore()
        val state = StreamShereState(store)
        state.createCommunity("Les Rétros", "Première version")
        val id = state.communities.first().id

        assertTrue(state.updateCommunityDescription(id, "  Deuxième version  "))
        assertEquals("Deuxième version", state.communities.first().description)
        assertEquals("Deuxième version", store.communities().first().description)
    }

    @Test
    fun un_membre_simple_ne_modifie_pas_la_description() {
        val state = StreamShereState(MemoryStore())
        state.createCommunity("Les Rétros", "Version du fondateur")
        val id = state.communities.first().id
        state.addCommunityMember(id, "Nora", "@nora")

        val ownerHandle = state.handle
        state.handle = "@nora"
        assertFalse(state.updateCommunityDescription(id, "Tentative"))
        assertEquals("Version du fondateur", state.communities.first().description)
        state.handle = ownerHandle
    }

    @Test
    fun une_communaute_inconnue_ne_change_pas() {
        val state = StreamShereState(MemoryStore())
        assertFalse(state.updateCommunityDescription("inexistante", "texte"))
    }

    @Test
    fun communityRolesOwnershipAndDeletion() {
        val store = MemoryStore()
        val state = StreamShereState(store)
        state.createCommunity("Bêta testeur")
        val community = state.communities.first()
        assertEquals(CommunityRole.OWNER, community.roleOf(state.handle))
        assertEquals(1, community.members.size)

        state.addCommunityMember(community.id, "Nora", "@nora")
        val nora = state.communities.first().members.first { it.handle == "@nora" }
        assertEquals(CommunityRole.MEMBER, nora.role)

        state.setCommunityRole(community.id, nora.id, CommunityRole.MODERATOR)
        assertEquals(CommunityRole.MODERATOR, state.communities.first().roleOf("@nora"))

        state.transferOwnership(community.id, nora.id)
        assertEquals(CommunityRole.OWNER, state.communities.first().roleOf("@nora"))
        assertEquals(CommunityRole.ADMIN, state.communities.first().roleOf(state.handle))

        state.deleteCommunity(community.id)
        assertEquals(1, state.communities.size)
    }

    @Test
    fun communityPostsAreStored() {
        val store = MemoryStore()
        val state = StreamShereState(store)
        state.createCommunity("Test")
        val id = state.communities.first().id
        state.postToCommunity(id, "Premier message")
        assertEquals(1, state.communityPosts(id).size)
        assertEquals("Premier message", store.communityPosts(id).first().text)
    }

    @Test
    fun founderAssignsAppRoles() {
        val state = StreamShereState(MemoryStore())
        state.createCommunity("Test")
        val id = state.communities.first().id
        state.addCommunityMember(id, "Nora", "@nora")

        assertEquals(AppRole.FOUNDER, state.appRoleOf(state.handle))
        assertEquals(AppRole.MEMBER, state.appRoleOf("@nora"))

        state.setAppRole("@nora", AppRole.BETA_TESTER)
        assertEquals(AppRole.BETA_TESTER, state.appRoleOf("@nora"))
        assertEquals(AppRole.BETA_TESTER, state.knownPeople().first { it.handle == "@nora" }.appRole)

        state.setAppRole(state.handle, AppRole.MEMBER)
        assertEquals(AppRole.FOUNDER, state.appRoleOf(state.handle))
    }

    @Test
    fun sharesOnlyIncreaseWhenRecorded() {
        val state = StreamShereState(MemoryStore())
        state.publish("Un partage", null)
        val id = state.posts.first().id

        assertEquals(0, state.posts.first().shares)
        state.markShared(id)
        assertEquals(1, state.posts.first().shares)
    }
}
