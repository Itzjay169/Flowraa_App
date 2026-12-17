package com.flowra.flowra

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.flowra.flowra.domain.model.AppThemeMode
import com.flowra.flowra.ui.components.AstryxBadge
import com.flowra.flowra.ui.components.AstryxBanner
import com.flowra.flowra.ui.components.AstryxButton
import com.flowra.flowra.ui.components.AstryxButtonVariant
import com.flowra.flowra.ui.components.AstryxCard
import com.flowra.flowra.ui.components.AstryxCardVariant
import com.flowra.flowra.ui.components.AstryxDivider
import com.flowra.flowra.ui.components.AstryxItem
import com.flowra.flowra.ui.components.AstryxProgressBar
import com.flowra.flowra.ui.components.AstryxProgressMark
import com.flowra.flowra.ui.components.AstryxSegment
import com.flowra.flowra.ui.components.AstryxSegmentedControl
import com.flowra.flowra.ui.theme.AstryxElevation
import com.flowra.flowra.ui.theme.AstryxThemeData
import com.flowra.flowra.ui.theme.AstryxThemePreset
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.FlowraaTheme
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class AstryxDesignSystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun presetFromKeyResolvesKnownKeysAndDefaultsSafely() {
        assertEquals(AstryxThemePreset.INDIGO, AstryxThemePreset.fromKey("indigo"))
        assertEquals(AstryxThemePreset.NEUTRAL, AstryxThemePreset.fromKey("neutral"))
        assertEquals(AstryxThemePreset.MATCHA, AstryxThemePreset.fromKey("matcha"))
        assertEquals(AstryxThemePreset.STONE, AstryxThemePreset.fromKey("stone"))
        assertEquals(AstryxThemePreset.BUTTER, AstryxThemePreset.fromKey("butter"))
        assertEquals(AstryxThemePreset.INDIGO, AstryxThemePreset.fromKey("unknown"))
        assertEquals(AstryxThemePreset.INDIGO, AstryxThemePreset.fromKey(null))
        assertEquals("Flowraa Indigo", AstryxThemePreset.INDIGO.displayName)
    }

    @Test
    fun allFivePresetsBuildLightAndDarkThemesWithAllFifteenTones() {
        for (preset in AstryxThemePreset.entries) {
            val lightAx = AstryxThemeData.forPreset(preset, isDark = false)
            val darkAx = AstryxThemeData.forPreset(preset, isDark = true)

            assertEquals(false, lightAx.isDark)
            assertEquals(true, darkAx.isDark)
            assertEquals(preset, lightAx.preset)
            assertEquals(preset, darkAx.preset)

            for (tone in AstryxTone.entries) {
                assertTrue(lightAx.tone(tone).solid.alpha > 0f)
                assertTrue(darkAx.tone(tone).solid.alpha > 0f)
            }

            assertEquals(0.dp, lightAx.shadowElevationDp(AstryxElevation.NONE))
            assertTrue(darkAx.shadowElevationDp(AstryxElevation.MED) > 0.dp)
        }
    }

    @Test
    fun localAstryxThemeFallsBackCleanlyWithoutFlowraaThemeWrapper() {
        var captured: AstryxThemeData? = null
        composeRule.setContent {
            captured = LocalAstryxTheme.current
        }
        assertNotNull(captured)
        assertEquals(AstryxThemePreset.INDIGO, captured!!.preset)
    }

    @Test
    fun astryxCardRendersAllVariantsAndHandlesClick() {
        var tapped = false
        composeRule.setContent {
            FlowraaTheme(preset = AstryxThemePreset.NEUTRAL, themeMode = AppThemeMode.DARK) {
                Column {
                    AstryxCard(
                        elevation = AstryxElevation.MED,
                        onClick = { tapped = true },
                    ) { Text("Interactive Card") }
                    AstryxCard(variant = AstryxCardVariant.MUTED) { Text("Muted Card") }
                    AstryxCard(
                        variant = AstryxCardVariant.TINTED,
                        tone = AstryxTone.SUCCESS,
                    ) { Text("Tinted Card") }
                    AstryxCard(variant = AstryxCardVariant.TRANSPARENT) { Text("Transparent Card") }
                }
            }
        }

        composeRule.onNodeWithText("Interactive Card").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Muted Card").assertIsDisplayed()
        composeRule.onNodeWithText("Tinted Card").assertIsDisplayed()
        composeRule.onNodeWithText("Transparent Card").assertIsDisplayed()
        assertTrue(tapped)
    }

    @Test
    fun astryxButtonTriggersClickAndRespectsIsLoading() {
        var count = 0
        composeRule.setContent {
            FlowraaTheme(preset = AstryxThemePreset.MATCHA, themeMode = AppThemeMode.LIGHT) {
                Column {
                    AstryxButton(
                        label = "Primary Action",
                        icon = Icons.Rounded.Bolt,
                        fillMaxWidth = true,
                        onClick = { count++ },
                    )
                    AstryxButton(
                        label = "Loading Action",
                        isLoading = true,
                        onClick = { count++ },
                    )
                    AstryxButton(
                        label = "Delete",
                        variant = AstryxButtonVariant.DESTRUCTIVE,
                        onClick = null,
                    )
                }
            }
        }

        composeRule.onNodeWithText("Primary Action").performClick()
        assertEquals(1, count)
        composeRule.onNodeWithText("Loading Action").assertDoesNotExist()
        composeRule.onNodeWithText("Delete").assertIsDisplayed()
    }

    @Test
    fun astryxBadgeLaysOutCleanlyInsideHorizontalScroll() {
        composeRule.setContent {
            FlowraaTheme(preset = AstryxThemePreset.BUTTER, themeMode = AppThemeMode.LIGHT) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    AstryxBadge(
                        label = "Active",
                        tone = AstryxTone.SUCCESS,
                        showStatusDot = true,
                    )
                    Spacer(Modifier.width(8.dp))
                    AstryxBadge(
                        label = "SOLID",
                        tone = AstryxTone.ACCENT,
                        isSolid = true,
                        isCompact = true,
                    )
                }
            }
        }
        composeRule.onNodeWithText("Active").assertIsDisplayed()
        composeRule.onNodeWithText("SOLID").assertIsDisplayed()
    }

    @Test
    fun astryxBannerExpandsCollapsibleBodyOnTap() {
        composeRule.setContent {
            FlowraaTheme(preset = AstryxThemePreset.STONE, themeMode = AppThemeMode.DARK) {
                AstryxBanner(
                    tone = AstryxTone.WARNING,
                    title = "Restricted Settings",
                    description = "How to enable Usage Access safely.",
                    isCollapsible = true,
                    initiallyExpanded = false,
                    body = { Text("Step 1: Open App Info") },
                )
            }
        }

        composeRule.onNodeWithText("Restricted Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Step 1: Open App Info").assertDoesNotExist()

        composeRule.onNodeWithText("Restricted Settings").performClick()
        composeRule.onNodeWithText("Step 1: Open App Info").assertIsDisplayed()
    }

    @Test
    fun astryxSegmentedControlSwitchesValuesCleanly() {
        var selected by mutableStateOf("day")
        composeRule.setContent {
            FlowraaTheme {
                AstryxSegmentedControl(
                    segments = listOf(
                        AstryxSegment("day", "Daily"),
                        AstryxSegment("week", "Weekly"),
                        AstryxSegment("month", "Monthly"),
                    ),
                    value = selected,
                    onChanged = { selected = it },
                )
            }
        }

        composeRule.onNodeWithText("Weekly").performClick()
        assertEquals("week", selected)
    }

    @Test
    fun astryxProgressBarAndAstryxItemRenderCleanly() {
        var itemTapped = false
        composeRule.setContent {
            FlowraaTheme(themeMode = AppThemeMode.DARK) {
                Column {
                    AstryxProgressBar(
                        value = 0.75f,
                        label = "Monthly Budget",
                        valueLabel = "75%",
                        tone = AstryxTone.ACCENT,
                        marks = listOf(AstryxProgressMark(0.8f, "80%")),
                    )
                    AstryxDivider()
                    AstryxItem(
                        icon = Icons.Rounded.Palette,
                        title = "Design Palette",
                        subtitle = "Astryx Neutral",
                        onClick = { itemTapped = true },
                    )
                }
            }
        }

        composeRule.onNodeWithText("Monthly Budget").assertIsDisplayed()
        composeRule.onNodeWithText("75%").assertIsDisplayed()
        composeRule.onNodeWithText("Design Palette").performClick()
        assertTrue(itemTapped)
    }
}
