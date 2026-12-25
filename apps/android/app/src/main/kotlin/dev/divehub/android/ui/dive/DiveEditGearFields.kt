package dev.divehub.android.ui.dive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.LargeTextFontScale
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.LocalButtonEndEdge
import dev.divehub.android.ui.components.LocalButtonStartEdge
import dev.divehub.android.ui.components.NumberField
import dev.divehub.android.ui.components.QuietActionTarget
import dev.divehub.shared.dive.CylinderProblem
import dev.divehub.shared.dive.DiveEditCylinder
import dev.divehub.shared.dive.DiveEditDraft
import dev.divehub.shared.dive.DiveEditLead
import dev.divehub.shared.dive.DiveEditSeriesOption
import dev.divehub.shared.tools.massFromDisplay
import dev.divehub.shared.tools.massIn
import dev.divehub.shared.tools.pressureFromDisplay
import dev.divehub.shared.tools.pressureIn
import java.util.Locale

private val PRESSURE_MATERIALS = listOf("aluminium", "steel", "carbon")
private val LEAD_PLACEMENTS = listOf("belt", "integrated", "trim", "ankle", "backplate", "other")

private val EntryGap = Spacing.s3
private val EntryBottomPadding = EditGutter
private val FirstEntryTopPadding = TightGap
private val LeadEntryTopPadding = Spacing.s3
private val EntryHeadingMinHeight = QuietActionTarget
private val ProblemIconSize = FormSmallIcon

private val EntryHeadingStyle: TextStyle = DiveHubText.label
private val ProblemStyle: TextStyle = DiveHubText.body.copy(fontSize = 13.sp, lineHeight = 18.sp)

/** The Dive's Cylinders in its edit form: divided entry blocks inside one tile, then the Add action. */
@Composable
internal fun CylindersFields(
    cylinders: List<DiveEditCylinder>,
    seriesOptions: List<DiveEditSeriesOption>,
    imperial: Boolean,
    locale: Locale,
    onEdit: ((DiveEditDraft) -> DiveEditDraft) -> Unit,
) {
    val repeatedSeries = cylinders.mapIndexedNotNull { index, cylinder ->
        cylinder.series?.let { index to it }
    }.groupBy { it.second }.values.flatMap { entries -> entries.drop(1).map { it.first } }.toSet()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(StackGap)) {
        if (cylinders.isEmpty()) {
            Text(
                stringResource(R.string.dive_edit_no_cylinders),
                style = SectionNoteStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            cylinders.forEachIndexed { index, cylinder ->
                CylinderEntry(
                    index = index,
                    cylinder = cylinder,
                    seriesOptions = seriesOptions,
                    imperial = imperial,
                    locale = locale,
                    seriesTwice = index in repeatedSeries,
                    showTopDivider = index > 0,
                    first = index == 0,
                    onChange = { changed ->
                        onEdit { draft ->
                            draft.setCylinders(draft.cylinders.toMutableList().also { it[index] = changed })
                        }
                    },
                    onRemove = {
                        onEdit { draft ->
                            draft.setCylinders(draft.cylinders.toMutableList().also { it.removeAt(index) })
                        }
                    },
                )
            }
        }
        if (cylinders.size < MAX_CYLINDERS) {
            CompositionLocalProvider(
                LocalButtonStartEdge provides true,
                LocalButtonEndEdge provides true,
            ) {
                Button(
                    stringResource(R.string.dive_edit_add_cylinder),
                    onClick = { onEdit { it.setCylinders(it.cylinders + DiveEditCylinder()) } },
                    modifier = Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Secondary,
                    icon = R.drawable.ic_plus,
                )
            }
        } else {
            Text(
                stringResource(R.string.dive_edit_cylinders_max, MAX_CYLINDERS),
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CylinderEntry(
    index: Int,
    cylinder: DiveEditCylinder,
    seriesOptions: List<DiveEditSeriesOption>,
    imperial: Boolean,
    locale: Locale,
    seriesTwice: Boolean,
    showTopDivider: Boolean,
    first: Boolean,
    onChange: (DiveEditCylinder) -> Unit,
    onRemove: () -> Unit,
) {
    val pressureUnit = if (imperial) {
        stringResource(R.string.tools_unit_pressure_imperial)
    } else {
        stringResource(R.string.tools_unit_pressure_metric)
    }
    Column(Modifier.fillMaxWidth()) {
        if (showTopDivider) FormDivider()
        Column(
            Modifier
                .fillMaxWidth()
                .padding(
                    top = if (first) FirstEntryTopPadding else EntryBottomPadding,
                    bottom = EntryBottomPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(EntryGap),
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = EntryHeadingMinHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                Text(
                    stringResource(R.string.dive_cylinder_n, index + 1),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = EntryHeadingStyle,
                )
                FormIconAction(
                    icon = R.drawable.ic_x,
                    label = stringResource(R.string.dive_edit_remove_cylinder, index + 1),
                    onClick = onRemove,
                )
            }
            if (cylinder.fromPod && cylinder.series != null) {
                Text(
                    stringResource(R.string.dive_cylinder_from_pod),
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FieldPair(
                first = {
                    GearNumberField(
                        rowKey = cylinder.key,
                        field = "volume",
                        label = stringResource(R.string.dive_edit_cylinder_volume),
                        unit = stringResource(R.string.dive_edit_unit_litres),
                        value = cylinder.volumeL,
                        locale = locale,
                        onChange = { onChange(cylinder.copy(volumeL = it)) },
                    )
                },
                second = {
                    GearNumberField(
                        rowKey = cylinder.key,
                        field = "workingPressure",
                        label = stringResource(R.string.dive_edit_cylinder_working_pressure),
                        unit = pressureUnit,
                        value = cylinder.workingPressureBar,
                        locale = locale,
                        display = { pressureIn(it, imperial) },
                        parse = { pressureFromDisplay(it, imperial) },
                        onChange = { onChange(cylinder.copy(workingPressureBar = it)) },
                    )
                },
            )
            ChoiceChips(label = stringResource(R.string.dive_edit_cylinder_material)) {
                EditChip(
                    label = stringResource(R.string.dive_edit_not_known),
                    selected = cylinder.material == null,
                    onClick = { onChange(cylinder.copy(material = null)) },
                )
                PRESSURE_MATERIALS.forEach { material ->
                    EditChip(
                        label = stringResource(materialLabel(material)),
                        selected = cylinder.material == material,
                        onClick = { onChange(cylinder.copy(material = material)) },
                    )
                }
            }
            val pressureError = cylinder.pressureProblem == CylinderProblem.END_ABOVE_START
            FieldPair(
                first = {
                    GearNumberField(
                        rowKey = cylinder.key,
                        field = "startPressure",
                        label = stringResource(R.string.dive_edit_cylinder_start_pressure),
                        unit = pressureUnit,
                        value = cylinder.startPressureBar,
                        locale = locale,
                        display = { pressureIn(it, imperial) },
                        parse = { pressureFromDisplay(it, imperial) },
                        onChange = { onChange(cylinder.copy(startPressureBar = it)) },
                    )
                },
                second = {
                    GearNumberField(
                        rowKey = cylinder.key,
                        field = "endPressure",
                        label = stringResource(R.string.dive_edit_cylinder_end_pressure),
                        unit = pressureUnit,
                        value = cylinder.endPressureBar,
                        locale = locale,
                        display = { pressureIn(it, imperial) },
                        parse = { pressureFromDisplay(it, imperial) },
                        error = if (pressureError) {
                            stringResource(R.string.dive_edit_cylinder_end_above_start)
                        } else {
                            null
                        },
                        onChange = { onChange(cylinder.copy(endPressureBar = it)) },
                    )
                },
            )
            val gasError = cylinder.gasProblem == CylinderProblem.GAS_OVER_100
            FieldPair(
                first = {
                    GearNumberField(
                        rowKey = cylinder.key,
                        field = "oxygen",
                        label = stringResource(R.string.dive_edit_cylinder_oxygen),
                        unit = stringResource(R.string.dive_edit_unit_percent),
                        value = cylinder.o2,
                        locale = locale,
                        error = if (gasError) {
                            stringResource(R.string.dive_edit_cylinder_gas_over_100)
                        } else {
                            null
                        },
                        onChange = { onChange(cylinder.copy(o2 = it)) },
                    )
                },
                second = {
                    GearNumberField(
                        rowKey = cylinder.key,
                        field = "helium",
                        label = stringResource(R.string.dive_edit_cylinder_helium),
                        unit = stringResource(R.string.dive_edit_unit_percent),
                        value = cylinder.he,
                        locale = locale,
                        onChange = { onChange(cylinder.copy(he = it)) },
                    )
                },
            )
            if (seriesOptions.isNotEmpty() || cylinder.series != null) {
                ChoiceChips(label = stringResource(R.string.dive_edit_cylinder_series)) {
                    EditChip(
                        label = stringResource(R.string.dive_edit_cylinder_no_series),
                        selected = cylinder.series == null,
                        onClick = { onChange(cylinder.copy(series = null, fromPod = false)) },
                    )
                    seriesOptions.forEach { option ->
                        EditChip(
                            label = seriesLabel(option),
                            selected = cylinder.series == option.series,
                            onClick = {
                                onChange(
                                    cylinder.copy(
                                        series = option.series,
                                        // The pod note only holds while the Cylinder is still tied to the series it came from.
                                        fromPod = cylinder.fromPod && option.series == cylinder.series,
                                    ),
                                )
                            },
                        )
                    }
                }
                if (seriesTwice) {
                    ProblemText(stringResource(R.string.dive_edit_cylinder_series_twice))
                }
            }
        }
    }
}

/** The Dive's Lead entries in its edit form: divided entry blocks, the Add action and the total of the complete list. */
@Composable
internal fun LeadFields(
    lead: List<DiveEditLead>,
    imperial: Boolean,
    locale: Locale,
    showEntries: Boolean,
    onAdd: () -> Unit,
    onEdit: ((DiveEditDraft) -> DiveEditDraft) -> Unit,
) {
    val massUnit = if (imperial) {
        stringResource(R.string.dive_edit_unit_pounds)
    } else {
        stringResource(R.string.dive_edit_unit_kilograms)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(StackGap)) {
        if (showEntries) {
            lead.forEachIndexed { index, entry ->
                LeadEntry(
                    index = index,
                    entry = entry,
                    imperial = imperial,
                    locale = locale,
                    massUnit = massUnit,
                    onRemove = {
                        onEdit { draft ->
                            draft.setLead(draft.lead.toMutableList().also { it.removeAt(index) })
                        }
                    },
                    onChange = { changed ->
                        onEdit { draft ->
                            draft.setLead(draft.lead.toMutableList().also { it[index] = changed })
                        }
                    },
                )
            }
        }
        if (lead.size < MAX_LEAD) {
            CompositionLocalProvider(
                LocalButtonStartEdge provides true,
                LocalButtonEndEdge provides true,
            ) {
                Button(
                    stringResource(R.string.dive_edit_add_lead),
                    onClick = onAdd,
                    modifier = Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Secondary,
                    icon = R.drawable.ic_plus,
                )
            }
        } else {
            Text(
                stringResource(R.string.dive_edit_lead_max, MAX_LEAD),
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showEntries) {
            val total = lead.takeIf { it.isNotEmpty() && it.all { entry -> entry.amountKg != null } }
                ?.sumOf { it.amountKg ?: 0.0 }
            total?.let {
                // A partial total would quietly leave an entry out: only the complete list is worth summing on screen.
                Text(
                    stringResource(
                        R.string.dive_edit_lead_total,
                        "${editNumber(massIn(it, imperial), locale)} $massUnit",
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LeadEntry(
    index: Int,
    entry: DiveEditLead,
    imperial: Boolean,
    locale: Locale,
    massUnit: String,
    onRemove: () -> Unit,
    onChange: (DiveEditLead) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        FormDivider()
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = LeadEntryTopPadding, bottom = EntryBottomPadding),
            verticalArrangement = Arrangement.spacedBy(EntryGap),
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = EntryHeadingMinHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                Text(
                    stringResource(R.string.dive_edit_lead_n, index + 1),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = EntryHeadingStyle,
                )
                FormIconAction(
                    icon = R.drawable.ic_x,
                    label = stringResource(R.string.dive_edit_remove_lead, index + 1),
                    onClick = onRemove,
                )
            }
            GearNumberField(
                rowKey = entry.key,
                field = "amount",
                label = stringResource(R.string.dive_edit_lead_amount),
                unit = massUnit,
                help = stringResource(R.string.dive_edit_lead_help),
                value = entry.amountKg,
                locale = locale,
                display = { massIn(it, imperial) },
                parse = { massFromDisplay(it, imperial) },
                onChange = { onChange(entry.copy(amountKg = it)) },
            )
            ChoiceChips(label = stringResource(R.string.dive_edit_lead_placement)) {
                EditChip(
                    label = stringResource(R.string.dive_edit_not_said),
                    selected = entry.placement == null,
                    onClick = { onChange(entry.copy(placement = null)) },
                )
                LEAD_PLACEMENTS.forEach { where ->
                    EditChip(
                        label = stringResource(placementLabel(where)),
                        selected = entry.placement == where,
                        onClick = { onChange(entry.copy(placement = where)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProblemText(message: String) {
    Row(
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalAlignment = Alignment.Top,
    ) {
        DiveHubIcon(
            icon = R.drawable.ic_circle_alert,
            contentDescription = null,
            tint = DiveHubColors.danger,
            modifier = Modifier.size(ProblemIconSize),
        )
        Text(message, style = ProblemStyle, color = DiveHubColors.danger)
    }
}

@Composable
private fun GearNumberField(
    rowKey: String,
    field: String,
    label: String,
    unit: String,
    value: Double?,
    locale: Locale,
    display: (Double) -> Double = { it },
    parse: (Double) -> Double = { it },
    help: String? = null,
    error: String? = null,
    onChange: (Double?) -> Unit,
) {
    // Keyed by the entry and the field, not the value: a typed decimal point must not be re-read as a number.
    var text by remember(rowKey, field) {
        mutableStateOf(value?.let { editNumber(display(it), locale) }.orEmpty())
    }
    NumberField(
        value = text,
        onValueChange = { typed ->
            text = typed
            onChange(parseEditDouble(typed)?.let(parse))
        },
        label = label,
        unit = unit,
        modifier = Modifier.fillMaxWidth(),
        help = help,
        error = error,
    )
}

private fun materialLabel(material: String): Int = when (material) {
    "aluminium" -> R.string.tools_material_aluminium
    "steel" -> R.string.tools_material_steel
    else -> R.string.tools_material_carbon
}

private fun placementLabel(placement: String): Int = when (placement) {
    "belt" -> R.string.dive_edit_placement_belt
    "integrated" -> R.string.dive_edit_placement_integrated
    "trim" -> R.string.dive_edit_placement_trim
    "ankle" -> R.string.dive_edit_placement_ankle
    "backplate" -> R.string.dive_edit_placement_backplate
    else -> R.string.dive_edit_placement_other
}

@Composable
private fun seriesLabel(option: DiveEditSeriesOption): String {
    val base = option.recordingName ?: stringResource(R.string.dive_recording_n, option.recordingIndex + 1)
    return if (option.podCount > 1) {
        "$base, ${stringResource(R.string.dive_edit_series_tank, option.podIndex + 1)}"
    } else {
        base
    }
}

private const val MAX_CYLINDERS = 12
private const val MAX_LEAD = 8
