package com.hereliesaz.logkitty.update

import com.hereliesaz.aznavrail.updates.AzUpdateChannel
import com.hereliesaz.aznavrail.updates.AzUpdateOffer
import com.hereliesaz.aznavrail.updates.AzUpdateResult
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateCheckerTest {
    @Test fun githubOfferRetainsVersionAndUrl() {
        val url = "https://github.com/HereLiesAz/LogKitty/releases/tag/v1.2.3.4"
        assertEquals(UpdateChecker.Result.Available(UpdateChecker.Source.GITHUB, "1.2.3.4", url),
            UpdateChecker.mapResult(AzUpdateResult.Available(AzUpdateChannel.GITHUB, AzUpdateOffer("1.2.3.4"), url)))
    }

    @Test fun skippedIsNotUpToDate() {
        assertEquals(UpdateChecker.Result.Failed(UpdateChecker.Source.GITHUB),
            UpdateChecker.mapResult(AzUpdateResult.Skipped(AzUpdateChannel.OTHER)))
    }

    @Test fun playOfferRetainsStoreLink() {
        val url = "https://play.google.com/store/apps/details?id=example"
        assertEquals(UpdateChecker.Result.Available(UpdateChecker.Source.PLAY, null, url),
            UpdateChecker.mapResult(AzUpdateResult.Available(AzUpdateChannel.PLAY, AzUpdateOffer("Build 45"), url)))
    }
}
