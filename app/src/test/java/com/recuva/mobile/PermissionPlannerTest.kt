package com.recuva.mobile

import com.recuva.mobile.domain.usecase.PermissionPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionPlannerTest {
    @Test fun android13_uses_granular_media_permissions() {
        val p = PermissionPlanner.requiredMediaPermissions(33)
        assertEquals(3, p.size)
        assertTrue(p.contains("android.permission.READ_MEDIA_IMAGES"))
    }
    @Test fun android12_uses_legacy_storage_permission() =
        assertEquals(listOf("android.permission.READ_EXTERNAL_STORAGE"), PermissionPlanner.requiredMediaPermissions(31))
    @Test fun mediastore_trash_needs_android_11() {
        assertFalse(PermissionPlanner.supportsMediaStoreTrash(29))
        assertTrue(PermissionPlanner.supportsMediaStoreTrash(30))
    }
    @Test fun notifications_permission_from_13() {
        assertFalse(PermissionPlanner.needsNotificationPermission(32))
        assertTrue(PermissionPlanner.needsNotificationPermission(33))
    }
}
