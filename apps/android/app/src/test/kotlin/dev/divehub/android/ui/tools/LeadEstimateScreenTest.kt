package dev.divehub.android.ui.tools

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performScrollToNode
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.components.ButtonRingSpace
import dev.divehub.shared.planning.CylinderMaterial
import dev.divehub.shared.planning.SuitType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class LeadEstimateScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the add cylinder fill spans the field edges`() {
        render(
            LeadEstimateUiState(
                loading = false,
                inputs = LeadInputs(
                    suit = SuitType.wetsuit,
                    thickness = "5",
                    cylinders = listOf(LeadCylinderInput("12", CylinderMaterial.steel)),
                ),
            ),
        )

        val field = compose.onNode(hasSetTextAction() and hasContentDescription("Thickness (mm)"))
            .getUnclippedBoundsInRoot()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Add a cylinder"))
        val button = compose.onNode(hasText("Add a cylinder") and hasClickAction()).getUnclippedBoundsInRoot()
        assertEquals("Add a cylinder visible left edge", field.left.value, (button.left + ButtonRingSpace).value, 1f)
        assertEquals("Add a cylinder visible right edge", field.right.value, (button.right - ButtonRingSpace).value, 1f)
    }

    private fun render(state: LeadEstimateUiState) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                LeadEstimateScreen(
                    state = state,
                    imperial = false,
                    onBack = {},
                    onOpenDive = {},
                    onChange = {},
                    onAddCylinder = {},
                    onRemoveCylinder = {},
                    onReload = {},
                )
            }
        }
    }
}
