package com.streamshere.app

import com.streamshere.app.update.UpdateService
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateServiceTest {

    @Test
    fun newerVersionCodeIsAnUpdate() {
        assertTrue(UpdateService.isNewer(remoteVersionCode = 3, localVersionCode = 2))
    }

    @Test
    fun sameVersionCodeIsNotAnUpdate() {
        assertFalse(UpdateService.isNewer(remoteVersionCode = 2, localVersionCode = 2))
    }

    @Test
    fun olderVersionCodeIsNotAnUpdate() {
        assertFalse(UpdateService.isNewer(remoteVersionCode = 1, localVersionCode = 2))
    }
}
