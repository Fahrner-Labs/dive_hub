package dev.divehub.android.ui.dive

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.Formats
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.LargeTextFontScale
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.TopBarActionButton
import dev.divehub.android.ui.components.FieldLabelGap
import dev.divehub.android.ui.components.FilterChip
import java.util.Locale

/** The shared form rhythm and fixed sizes of the Dive edit screen, kept out of both screen files. */
internal val StackGap = Spacing.s4
internal val FormLabelGap = FieldLabelGap
internal val EditGutter = Spacing.s4 - Spacing.s1 / 2
internal val TightGap = Spacing.s1 / 2
internal val DividerHeight = Spacing.s1 / 4
internal val FormSmallIcon = Spacing.s4 + TightGap
internal val NotesMinHeight = Spacing.s7 * 2 + Spacing.s5
internal val StepperValueMinWidth = Spacing.s6 * 3 + Spacing.s2
internal val MinPairFieldWidth = Spacing.s6 * 5 + Spacing.s2
internal val ParticipantRowMinHeight = Spacing.s7 + Spacing.s2
internal val SkeletonBlockHeight = EditGutter
internal val FormFieldLabelStyle: TextStyle = DiveHubText.label.copy(fontSize = 13.sp, lineHeight = 17.sp)
internal val SectionNoteStyle: TextStyle = DiveHubText.body.copy(fontSize = 14.sp, lineHeight = 20.sp)

/** A 1 dp `line` divider between form rows, the same hairline a tile's rows draw. */
@Composable
internal fun FormDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(DividerHeight)
            .background(DiveHubColors.border),
    )
}

@Composable
internal fun FormFieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        style = FormFieldLabelStyle,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

/** A wrapping single-select group of kit chips, under its field label, announced as a radio group. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChoiceChips(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable FlowRowScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        FormFieldLabel(label)
        Spacer(Modifier.height(FormLabelGap))
        FlowRow(
            Modifier
                .fillMaxWidth()
                .selectableGroup()
                .semantics { contentDescription = label },
            horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            content = content,
        )
    }
}

/** The form's single-select chip: the kit chip as a radio option with a check mark. */
@Composable
internal fun EditChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(label = label, selected = selected, onClick = onClick, role = Role.RadioButton)
}

/** A 48 dp icon target with the kit press overlay, focus ring and accessible name. */
@Composable
internal fun FormIconAction(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true,
) {
    TopBarActionButton(
        icon = icon,
        label = label,
        tint = tint,
        interactions = remember { MutableInteractionSource() },
        onClick = onClick,
        enabled = enabled,
    )
}

/** Two fields on one line, or one above the other when the text no longer fits beside itself (font scale or width). */
@Composable
internal fun FieldPair(first: @Composable () -> Unit, second: @Composable () -> Unit) {
    val largeText = LocalDensity.current.fontScale >= LargeTextFontScale
    BoxWithConstraints {
        if (!largeText && maxWidth >= MinPairFieldWidth * 2 + Spacing.s3) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                Box(Modifier.weight(1f)) { first() }
                Box(Modifier.weight(1f)) { second() }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                first()
                second()
            }
        }
    }
}

/** A number the way an edit field shows it: no trailing zero, at most one decimal, the UI language's separator. */
internal fun editNumber(value: Double, locale: Locale): String =
    if (value == value.toLong().toDouble()) {
        Formats.number(locale, value.toInt())
    } else {
        Formats.decimal(locale, value, 1)
    }

internal fun parseEditDouble(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()

internal fun parseEditInt(text: String): Int =
    text.trim().toIntOrNull() ?: 0

