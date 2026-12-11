package com.egyphs.agalaqoddam

import androidx.compose.ui.unit.dp
import com.egyphs.agalaqoddam.ads.AdConfig
import com.egyphs.agalaqoddam.billing.IapManager
import com.egyphs.agalaqoddam.billing.IapUiState
import com.egyphs.agalaqoddam.ui.AppScreen
import com.egyphs.agalaqoddam.ui.GameUiState
import com.egyphs.agalaqoddam.ui.WindowWidthTier
import com.egyphs.agalaqoddam.ui.widthTierFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AgalaResponsiveUiTest {

    private fun uiFile(name: String): String {
        val dir = listOf(
            File("src/main/java/com/example/ui"),
            File("app/src/main/java/com/example/ui")
        ).first { it.exists() }
        return File(dir, name).readText()
    }

    private fun billingFile(name: String): String {
        val dir = listOf(
            File("src/main/java/com/example/billing"),
            File("app/src/main/java/com/example/billing")
        ).first { it.exists() }
        return File(dir, name).readText()
    }

    @Test
    fun `width tier breakpoints cover compact, medium, and expanded viewports`() {
        assertEquals(WindowWidthTier.COMPACT, widthTierFor(319.dp))
        assertEquals(WindowWidthTier.COMPACT, widthTierFor(359.dp))
        assertEquals(WindowWidthTier.MEDIUM, widthTierFor(360.dp))
        assertEquals(WindowWidthTier.MEDIUM, widthTierFor(599.dp))
        assertEquals(WindowWidthTier.EXPANDED, widthTierFor(600.dp))
        assertEquals(WindowWidthTier.EXPANDED, widthTierFor(840.dp))
    }

    @Test
    fun `responsive button label strictly disables wrapping across screens and modals`() {
        val components = uiFile("Components.kt")
        assertTrue(components.contains("fun ResponsiveButtonLabel("))
        assertTrue(components.contains("maxLines = 1"))
        assertTrue(components.contains("softWrap = false"))
        assertTrue(components.contains("overflow = TextOverflow.Ellipsis"))
        assertTrue(components.contains("heightIn(min = 48.dp)"))

        val regionMap = uiFile("RegionMapScreen.kt")
        assertTrue(regionMap.contains("BoxWithConstraints("))
        assertTrue(regionMap.contains("WindowInsets.safeDrawing"))
        assertTrue(regionMap.contains("widthTierFor("))
        assertTrue(regionMap.contains("district_expanded_grid"))
        assertTrue(regionMap.contains("ResponsiveButtonLabel("))
        assertTrue(regionMap.contains("testTag(\"play_now_button\")"))
        assertTrue(regionMap.contains("testTag(\"settings_button\")"))

        val gameplay = uiFile("GameplayScreen.kt")
        assertTrue(gameplay.contains("WindowInsets.safeDrawing"))
        assertTrue(gameplay.contains("ResponsiveButtonLabel("))
        assertTrue(gameplay.contains("FlowRow("))
        assertTrue(gameplay.contains("testTag(\"undo_button\")"))
        assertTrue(gameplay.contains("testTag(\"reset_button\")"))
        assertTrue(gameplay.contains("testTag(\"hint_button\")"))

        val modals = uiFile("Modals.kt")
        assertTrue(modals.contains("testTag(\"vip_purchase_button\")"))
        assertTrue(modals.contains("testTag(\"restore_purchases_button\")"))
        assertTrue(modals.contains("testTag(\"next_level_button\")"))
        assertTrue(modals.contains("testTag(\"replay_level_button\")"))
        assertTrue(modals.contains("testTag(\"result_map_button\")"))
        assertTrue(modals.contains("FlowRow("))
        assertTrue(modals.contains("ResponsiveButtonLabel("))
    }

    @Test
    fun `banners and automatic post-round interstitials are completely removed`() {
        assertFalse(AdConfig.AUTO_INTERSTITIALS_ENABLED)

        val components = uiFile("Components.kt")
        val regionMap = uiFile("RegionMapScreen.kt")
        val modals = uiFile("Modals.kt")

        assertFalse("AdaptiveBannerBar must be removed", components.contains("AdaptiveBannerBar"))
        assertFalse("AdView must not appear in UI components", components.contains("AdView"))
        assertFalse("RegionMapScreen must not render banner bars", regionMap.contains("banner_ad_bar") || regionMap.contains("AdaptiveBannerBar"))
        assertFalse("Victory modal must never trigger automatic interstitials", modals.contains("maybeShowInterstitial"))
        assertFalse("Victory joke copy must be removed from LevelResultModal", modals.contains("winJokeAr"))
    }

    @Test
    fun `two stage splash screen configures studio and game stages with safe insets`() {
        val splash = uiFile("SplashScreen.kt")
        assertTrue(splash.contains("AppScreen.SPLASH_STUDIO"))
        assertTrue(splash.contains("img_egyphs_studio_logo"))
        assertTrue(splash.contains("img_app_logo_fg"))
        assertTrue(splash.contains("splash_studio_stage"))
        assertTrue(splash.contains("splash_game_stage"))
        assertTrue(splash.contains("WindowInsets.safeDrawing"))

        val defaultState = GameUiState()
        assertEquals(AppScreen.SPLASH_STUDIO, defaultState.currentScreen)
    }

    @Test
    fun `google play billing iap manager implements purchase, acknowledgement, and restore`() {
        assertEquals("agala_open_road_remove_ads", IapManager.SKU_OPEN_ROAD_VIP)
        val initialState = IapUiState()
        assertFalse(initialState.isOwned)
        assertFalse(initialState.isPurchaseInProgress)

        val iapSource = billingFile("IapManager.kt")
        assertTrue(iapSource.contains("enableOneTimeProducts()"))
        assertTrue(iapSource.contains("enableAutoServiceReconnection()"))
        assertTrue(iapSource.contains("queryProductDetailsAsync"))
        assertTrue(iapSource.contains("launchBillingFlow"))
        assertTrue(iapSource.contains("acknowledgePurchase"))
        assertTrue(iapSource.contains("queryPurchasesAsync"))
    }
}
