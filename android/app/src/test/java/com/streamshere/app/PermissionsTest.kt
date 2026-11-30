package com.streamshere.app

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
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
    fun theAppNeverAsksToInstallOtherApps() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val permissions = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions
            .orEmpty()

        assertFalse(
            permissions.contains("android.permission.REQUEST_INSTALL_PACKAGES")
        )
    }
}
