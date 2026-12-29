package com.wolfeleo2.fika.settings

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppUpdatesTest {
    @Test
    fun comparesVersionsByNumber() {
        assertTrue(isNewerVersion("v1.1", "1.0"))
        assertTrue(isNewerVersion("1.10.0", "1.9.3"))
        assertFalse(isNewerVersion("v1.0.0", "1.0"))
        assertFalse(isNewerVersion("0.9", "1.0"))
    }
}
