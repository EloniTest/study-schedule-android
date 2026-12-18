package com.studyschedule.app.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {
    @Test
    fun newerPatchMajorAndMinorVersionsAreDetected() {
        assertTrue(UpdateVersion.isNewer("v0.5.1", "0.5.0"))
        assertTrue(UpdateVersion.isNewer("v0.6.0", "0.5.9"))
        assertTrue(UpdateVersion.isNewer("v1.0.0", "0.99.99"))
    }

    @Test
    fun sameOrOlderVersionIsNotAnUpdate() {
        assertFalse(UpdateVersion.isNewer("v0.5.0", "0.5.0"))
        assertFalse(UpdateVersion.isNewer("v0.4.9", "0.5.0"))
    }

    @Test
    fun versionWithLeadingZeroIsComparedNumerically() {
        assertTrue(UpdateVersion.isNewer("v0.10.0", "0.9.0"))
        assertFalse(UpdateVersion.isNewer("v0.09.0", "0.10.0"))
    }

    @Test
    fun unsupportedTagsAreIgnored() {
        assertFalse(UpdateVersion.isNewer("v0.5.1-rc1", "0.5.0"))
        assertFalse(UpdateVersion.isNewer("latest", "0.5.0"))
        assertFalse(UpdateVersion.isNewer("v0.5", "0.5.0"))
        assertFalse(UpdateVersion.isNewer("0.5.1", "0.5.0"))
    }
}
