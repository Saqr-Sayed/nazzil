package com.saqr.nazzil.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionRulesTest {
    private val notifications = "android.permission.POST_NOTIFICATIONS"
    private val storage = "android.permission.WRITE_EXTERNAL_STORAGE"

    @Test
    fun api26To28RequiresOnlyStorage() {
        for (sdk in 26..28) assertEquals(listOf(storage), PermissionRules.requiredPermissions(sdk))
    }

    @Test
    fun api29To32RequiresNothing() {
        for (sdk in 29..32) assertEquals(emptyList<String>(), PermissionRules.requiredPermissions(sdk))
    }

    @Test
    fun api33AndAboveRequiresOnlyNotifications() {
        for (sdk in listOf(33, 34, 35, 36)) {
            assertEquals(listOf(notifications), PermissionRules.requiredPermissions(sdk))
        }
    }

    @Test
    fun storageDenialOnlyBlocksOnApi26To28() {
        assertTrue(PermissionRules.storageDenied(26, mapOf(storage to false)))
        assertTrue(PermissionRules.storageDenied(28, emptyMap()))
        assertFalse(PermissionRules.storageDenied(28, mapOf(storage to true)))
        assertFalse(PermissionRules.storageDenied(33, mapOf(notifications to false)))
        assertFalse(PermissionRules.storageDenied(29, emptyMap()))
    }
}
