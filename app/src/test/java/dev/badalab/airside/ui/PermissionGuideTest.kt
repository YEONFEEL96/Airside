package dev.badalab.airside.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionGuideTest {
    @Test
    fun android13Plus_showsBluetoothWifiAndOptionalNotificationsOnly() {
        val items = PermissionGuide.itemsForSdk(34)
        assertEquals(
            listOf(PermissionKind.BLUETOOTH, PermissionKind.NEARBY_WIFI, PermissionKind.NOTIFICATIONS),
            items.map { it.kind },
        )
        assertTrue(items[0].required)
        assertTrue(items[1].required)
        assertFalse(items[2].required)
    }

    @Test
    fun android12_showsBluetoothAndLocation() {
        val items = PermissionGuide.itemsForSdk(31)
        assertEquals(
            listOf(PermissionKind.BLUETOOTH, PermissionKind.LOCATION),
            items.map { it.kind },
        )
        assertTrue(items.all { it.required })
    }

    @Test
    fun android11_showsLocationOnly() {
        val items = PermissionGuide.itemsForSdk(30)
        assertEquals(listOf(PermissionKind.LOCATION), items.map { it.kind })
        assertTrue(items.single().required)
    }
}
