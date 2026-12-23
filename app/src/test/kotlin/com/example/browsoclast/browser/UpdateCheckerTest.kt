package com.example.browsoclast.browser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun detectsNewerSemanticVersions() {
        assertTrue(UpdateChecker.isNewerVersion("1.0", "v1.1.0"))
        assertTrue(UpdateChecker.isNewerVersion("1.0.0", "v1.0.1"))
        assertTrue(UpdateChecker.isNewerVersion("1.9", "v2.0.0"))
        assertTrue(UpdateChecker.isNewerVersion("1.0", "1.1-beta"))
    }

    @Test
    fun returnsFalseForSameOrOlderVersions() {
        assertFalse(UpdateChecker.isNewerVersion("1.0", "v1.0.0"))
        assertFalse(UpdateChecker.isNewerVersion("1.2.0", "v1.1.9"))
        assertFalse(UpdateChecker.isNewerVersion("2.0", "v1.9.9"))
        assertFalse(UpdateChecker.isNewerVersion("1.0", ""))
        assertFalse(UpdateChecker.isNewerVersion("1.0", "invalid"))
    }
}
