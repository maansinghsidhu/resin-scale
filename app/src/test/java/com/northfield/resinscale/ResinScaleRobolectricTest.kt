package com.northfield.resinscale

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.northfield.resinscale.data.ai.SlabVoidAnalyzerRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp-xxhdpi")
class ResinScaleRobolectricTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun pourLab_coldStartsWithCanvasAndLiveCalculations() {
        composeRule.onNodeWithTag("pour_depth_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("total_volume_readout").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("part_a_readout").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("part_b_readout").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("unit_toggle_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("geom_cylinder").performScrollTo().performClick()
        composeRule.onNodeWithTag("total_volume_readout").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun workbenchNavigation_exercisesCatalystVaultAndPreviewPro() {
        // Trigger exotherm warning with Tabletop 1:1 on deep pour, then auto-split
        composeRule.onNodeWithTag("resin_chip_sys_tabletop_1_1").performClick()
        composeRule.onNodeWithTag("auto_split_layers_button").performScrollTo().performClick()

        // Save pour to Vault
        composeRule.onNodeWithTag("save_pour_button").performScrollTo().performClick()

        // Open Catalyst Lab & start timer
        composeRule.onNodeWithTag("nav_catalyst").performClick()
        composeRule.onNodeWithTag("scale_part_a_target").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("start_timer_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pot_life_countdown_text").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("timer_poured_button").performScrollTo().performClick()

        // Open Vault & verify saved pour + tabs
        composeRule.onNodeWithTag("nav_vault").performClick()
        composeRule.onNodeWithTag("vault_tab_systems").performClick()
        composeRule.onNodeWithTag("vault_tab_molds").performClick()

        // Open Studio & toggle Preview Pro
        composeRule.onNodeWithTag("nav_studio").performClick()
        composeRule.onNodeWithTag("preview_pro_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pro_active_badge").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun slabAnalyzer_fallsBackGracefullyOffline() = runTest {
        val repo = SlabVoidAnalyzerRepository(ApplicationProvider.getApplicationContext())
        val estimate = repo.analyzeSlabPhoto(bitmap = null, scaleHintInches = 54.0)
        assertTrue(estimate.isOfflinePreview)
        assertTrue(estimate.voidAreaPercent > 0.0)
        assertTrue(estimate.recommendedLayers >= 1)
    }
}
