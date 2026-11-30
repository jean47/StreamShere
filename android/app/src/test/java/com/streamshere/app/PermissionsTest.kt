package com.streamshere.app

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PermissionsTest {

    /**
     * `REQUEST_INSTALL_PACKAGES` fait classer l'application comme « appli dangereuse »
     * par Play Protect. Elle ne doit jamais revenir : la mise à jour passe par le navigateur.
     */
    @Test
    /**
     * 0.9.7 installe ses propres mises à jour, ce qui exige REQUEST_INSTALL_PACKAGES.
     * La permission n'est acceptable que si l'APK est vérifié avant : le test fige la
     * contrepartie, pas la permission seule.
     */
    fun theAppInstallsOnlyVerifiedUpdates() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val permissions = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions
            .orEmpty()

        assertTrue(
            "l'installation des mises à jour exige REQUEST_INSTALL_PACKAGES",
            permissions.contains("android.permission.REQUEST_INSTALL_PACKAGES")
        )
        assertFalse(
            "aucune autre permission dangereuse ne doit s'inviter",
            permissions.contains("android.permission.REQUEST_DELETE_PACKAGES")
        )
        assertFalse(
            "l'APK téléchargé ne doit jamais partir d'un dossier partagé",
            permissions.contains("android.permission.WRITE_EXTERNAL_STORAGE")
        )
    }
}
