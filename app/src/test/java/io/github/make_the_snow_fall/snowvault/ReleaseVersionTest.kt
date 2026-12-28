package io.github.make_the_snow_fall.snowvault

import io.github.make_the_snow_fall.snowvault.updates.ReleaseVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseVersionTest {
    @Test fun newerPreviewAndStableVersions() {
        assertTrue(ReleaseVersion.compare("v0.3.0-beta.2", "0.3.0-beta.1") > 0)
        assertTrue(ReleaseVersion.compare("v0.3.0", "0.3.0-beta.9") > 0)
        assertTrue(ReleaseVersion.compare("v0.4.0-alpha.1", "0.3.0") > 0)
    }

    @Test fun olderAndEqualVersions() {
        assertTrue(ReleaseVersion.compare("v0.2.0", "0.3.0-beta.1") < 0)
        assertEquals(0, ReleaseVersion.compare("v0.3.0-beta.1", "0.3.0-beta.1"))
        assertTrue(ReleaseVersion.compare("0.3.0-beta.1", "0.3.0-beta.2") < 0)
    }

    @Test fun numericPrereleasePartsHaveNumericOrder() {
        assertTrue(ReleaseVersion.compare("0.3.0-beta.10", "0.3.0-beta.2") > 0)
    }
}
