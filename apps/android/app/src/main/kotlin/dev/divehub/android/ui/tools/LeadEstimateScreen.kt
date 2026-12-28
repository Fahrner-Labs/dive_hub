package dev.divehub.android.ui.tools

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTopBar
import dev.divehub.android.ui.Formats
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.FilterChip
import dev.divehub.android.ui.components.LocalButtonEndEdge
import dev.divehub.android.ui.components.LocalButtonStartEdge
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.NumberField as KitNumberField
import dev.divehub.android.ui.components.Skeleton
import dev.divehub.android.ui.components.SkeletonTextBlock
import dev.divehub.android.ui.components.SkeletonTextLine
import dev.divehub.android.ui.components.Tile
import dev.divehub.android.ui.components.TileTitleStyle
import dev.divehub.android.ui.formatSyncTime
import dev.divehub.api.models.ApiDiversIdLeadEstimateGet200Response
import dev.divehub.api.models.ApiDiversIdLeadEstimateGet200ResponseAdjustmentsItem
import dev.divehub.api.models.ApiDiversIdLeadEstimateGet200ResponseBasisDivesItem
import dev.divehub.api.models.ApiDiversIdLeadEstimateGet200ResponseMissingItem
import dev.divehub.shared.planning.CylinderMaterial
import dev.divehub.shared.planning.SiteWaterType
import dev.divehub.shared.planning.SuitType
import dev.divehub.shared.planning.SuitUndergarment
import dev.divehub.shared.tools.MAX_PLAN_CYLINDERS
import java.util.Locale

/** The answer region of the lead estimate (FAH-1004); skeleton and loaded form share the tag. */
internal const val LeadAnswerTag = "tools-lead-answer"

private val LeadGutter = 14.dp
private val LeadGap = 14.dp
private val LeadBottom = 24.dp
private val StepSize = 24.dp
private val StepBorder = 1.5.dp
private val LinkIcon = 16.dp
private val StepMaxFontScale = 1.2f
private val LinkTarget = 48.dp

private val Body14Style: TextStyle = DiveHubText.body.copy(fontSize = 14.sp, lineHeight = 20.sp)
private val BigFigureStyle: TextStyle = DiveHubText.hero.copy(fontSize = 30.sp, lineHeight = 33.sp, letterSpacing = 0.sp)
private val FigureUnitStyle: TextStyle = DiveHubText.body.copy(fontSize = 16.sp, lineHeight = 20.sp)
private val PointLabelStyle: TextStyle = DiveHubText.label.copy(fontSize = 13.sp, lineHeight = 17.sp)

/** The lead estimate route; the owned Diver's history is read from the synced store when the screen opens. */
@Composable
fun LeadEstimateRoute(
    viewModel: LeadEstimateViewModel,
    units: String?,
    onBack: () -> Unit,
    onOpenDive: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val imperial = Formats.imperial(units, locale)
    LaunchedEffect(Unit) { viewModel.start(imperial) }
    LaunchedEffect(imperial) { viewModel.setUnits(imperial) }
    LeadEstimateScreen(
        state = state,
        imperial = imperial,
        onBack = onBack,
        onOpenDive = onOpenDive,
        onChange = viewModel::update,
        onAddCylinder = viewModel::addCylinder,
        onRemoveCylinder = viewModel::removeCylinder,
        onReload = viewModel::reload,
    )
}

/**
 * The lead estimate against the synced store (FAH-276; ADR 0031), rebuilt from the kit and the approved F5 frame
 * (FAH-768, A-18): the conditions, the estimate with its range, reasons and confidence in words, the adjustments,
 * what is missing, the weight check in every state, and the staleness label on every personalized result.
 */
@Composable
fun LeadEstimateScreen(
    state: LeadEstimateUiState,
    imperial: Boolean,
    onBack: () -> Unit,
    onOpenDive: (String) -> Unit,
    onChange: ((LeadInputs) -> LeadInputs) -> Unit,
    onAddCylinder: () -> Unit,
    onRemoveCylinder: (Int) -> Unit,
    onReload: () -> Unit,
) {
    Scaffold(
        topBar = {
            DiveHubTopBar(
                title = stringResource(R.string.tools_lead_title),
                onBack = onBack,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = LeadGutter, end = LeadGutter, top = Spacing.s1, bottom = LeadBottom),
            verticalArrangement = Arrangement.spacedBy(LeadGap),
        ) {
            Notice(
                text = "",
                title = stringResource(R.string.tools_notice),
                level = NoticeLevel.Info,
            )
            ConditionsTile(state.inputs, onChange, onAddCylinder, onRemoveCylinder)
            Skeleton(
                loading = state.loading,
                modifier = Modifier.fillMaxWidth().testTag(LeadAnswerTag),
                skeleton = { LeadSkeleton() },
                content = {
                    Column(verticalArrangement = Arrangement.spacedBy(LeadGap)) {
                        LeadAnswer(state, imperial, onOpenDive, onReload)
                    }
                },
            )
            if (!state.loading) {
                WeightCheckTile(state.answer, imperial)
                LeadNote(stringResource(R.string.tools_estimate_short))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionsTile(
    inputs: LeadInputs,
    onChange: ((LeadInputs) -> LeadInputs) -> Unit,
    onAddCylinder: () -> Unit,
    onRemoveCylinder: (Int) -> Unit,
) {
    Tile {
        Text(stringResource(R.string.tools_lead_conditions), style = TileTitleStyle)
        ChoiceGroup(stringResource(R.string.tools_water)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                SiteWaterType.entries.forEach { water ->
                    FilterChip(
                        label = leadWaterName(water),
                        selected = inputs.water == water,
                        onClick = { onChange { it.copy(water = water) } },
                    )
                }
            }
        }
        ChoiceGroup(stringResource(R.string.tools_lead_suit)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                SuitType.entries.forEach { suit ->
                    FilterChip(
                        label = suitName(suit),
                        selected = inputs.suit == suit,
                        onClick = {
                            onChange {
                                it.copy(
                                    suit = suit,
                                    thickness = it.thickness.takeIf { _ -> suit == SuitType.wetsuit || suit == SuitType.semidry }.orEmpty(),
                                    hood = it.hood.takeIf { _ -> suit != SuitType.none },
                                    undergarment = it.undergarment.takeIf { _ -> suit == SuitType.drysuit },
                                )
                            }
                        },
                    )
                }
            }
        }
        if (inputs.suit == SuitType.wetsuit || inputs.suit == SuitType.semidry) {
            KitNumberField(
                value = inputs.thickness,
                label = stringResource(R.string.tools_lead_thickness),
                unit = "mm",
                modifier = Modifier.fillMaxWidth(),
                onValueChange = { value -> onChange { it.copy(thickness = value) } },
            )
        }
        if (inputs.suit == SuitType.drysuit) {
            ChoiceGroup(stringResource(R.string.tools_lead_undergarment)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                ) {
                    listOf(null, SuitUndergarment.light, SuitUndergarment.medium, SuitUndergarment.heavy).forEach { undergarment ->
                        FilterChip(
                            label = undergarmentName(undergarment),
                            selected = inputs.undergarment == undergarment,
                            onClick = { onChange { it.copy(undergarment = undergarment) } },
                        )
                    }
                }
            }
        }
        if (inputs.suit != SuitType.none) {
            ChoiceGroup(stringResource(R.string.tools_lead_hood)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                ) {
                    listOf(null, true, false).forEach { hood ->
                        FilterChip(
                            label = hoodName(hood),
                            selected = inputs.hood == hood,
                            onClick = { onChange { it.copy(hood = hood) } },
                        )
                    }
                }
            }
        }
    }
    Tile {
        Text(stringResource(R.string.tools_lead_cylinders), style = TileTitleStyle)
        inputs.cylinders.forEachIndexed { index, cylinder ->
            InsetBlock {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.tools_lead_cylinder_n, index + 1),
                        modifier = Modifier.weight(1f),
                        style = DiveHubText.label,
                    )
                    RemoveButton(
                        onClick = { onRemoveCylinder(index) },
                        onClickLabel = stringResource(R.string.tools_lead_remove_cylinder, index + 1),
                    )
                }
                KitNumberField(
                    value = cylinder.volume,
                    label = stringResource(R.string.tools_lead_volume),
                    unit = stringResource(R.string.tools_unit_litres),
                    modifier = Modifier.fillMaxWidth(),
                    onValueChange = { value ->
                        onChange { it.copy(cylinders = it.cylinders.mapIndexed { i, row -> if (i == index) row.copy(volume = value) else row }) }
                    },
                )
                ChoiceGroup(stringResource(R.string.tools_lead_material)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                    ) {
                        listOf(null, CylinderMaterial.aluminium, CylinderMaterial.steel, CylinderMaterial.carbon).forEach { material ->
                            FilterChip(
                                label = materialName(material),
                                selected = cylinder.material == material,
                                onClick = {
                                    onChange {
                                        it.copy(cylinders = it.cylinders.mapIndexed { i, row -> if (i == index) row.copy(material = material) else row })
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
        if (inputs.cylinders.size < MAX_PLAN_CYLINDERS) {
            CompositionLocalProvider(
                LocalButtonStartEdge provides true,
                LocalButtonEndEdge provides true,
            ) {
                Button(
                    text = stringResource(R.string.tools_lead_add_cylinder),
                    onClick = onAddCylinder,
                    modifier = Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Secondary,
                    icon = R.drawable.ic_plus,
                )
            }
        }
    }
}

@Composable
private fun LeadAnswer(
    state: LeadEstimateUiState,
    imperial: Boolean,
    onOpenDive: (String) -> Unit,
    onReload: () -> Unit,
) {
    if (state.storeError != null) {
        StoreErrorBlock(onReload)
        return
    }
    val answer = state.answer
    Tile {
        Text(stringResource(R.string.tools_lead_answer), style = TileTitleStyle)
        if (state.personalized) {
            SyncStatusLine(state.syncedAt, state.profilesComplete, state.detailsComplete)
        }
        when {
            state.error != null -> Notice(
                text = toolErrorMessage(state.error),
                level = NoticeLevel.Danger,
                announce = true,
            )
            answer == null -> LeadNote(stringResource(R.string.tools_lead_empty))
            answer.total == null || answer.range == null -> {
                if (!state.detailsComplete) {
                    Notice(
                        text = stringResource(R.string.tools_lead_syncing_body),
                        title = stringResource(R.string.tools_lead_syncing),
                        level = NoticeLevel.Info,
                        announce = true,
                        icon = R.drawable.ic_refresh_cw,
                    )
                } else {
                    Notice(
                        text = stringResource(R.string.tools_lead_no_number_body),
                        title = stringResource(R.string.tools_lead_no_number),
                        level = NoticeLevel.Info,
                        announce = true,
                    )
                }
            }
            else -> {
                if (!state.detailsComplete) {
                    Notice(
                        text = stringResource(R.string.tools_lead_syncing_body),
                        title = stringResource(R.string.tools_lead_syncing),
                        level = NoticeLevel.Info,
                        announce = true,
                        icon = R.drawable.ic_refresh_cw,
                    )
                }
                StartingPoint(answer)
            }
        }
        if (answer != null && answer.total != null && answer.range != null) {
            Basis(answer, state.detailsComplete, onOpenDive)
        }
    }
    if (answer != null && state.error == null) {
        AdjustmentsTile(answer, imperial)
        MissingTile(answer, skipBodyWeight = answer.total == null && state.detailsComplete)
        if (answer.leftOut.noWaterType > 0) {
            Notice(
                text = pluralStringResource(R.plurals.tools_lead_left_out, answer.leftOut.noWaterType, answer.leftOut.noWaterType),
                level = NoticeLevel.Info,
                announce = true,
            )
        }
    }
}

/**
 * The skeleton of the default estimate (FAH-1004): the answer tile with the sync line, the starting point, the range,
 * the confidence, the note and a one-dive basis, then the adjustments tile with two adjustments and the reserve line,
 * the real titles and static labels with a bar for each figure and sentence. An answer with another shape (a missing
 * item, more dives) has another height; the default estimate is what the skeleton matches.
 */
@Composable
private fun LeadSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(LeadGap)) {
        Tile {
            Text(stringResource(R.string.tools_lead_answer), style = TileTitleStyle)
            SkeletonTextBlock(DiveHubText.meta, stringResource(R.string.tools_synced_at, "18 Nov 2026, 09:00"))
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                Text(
                    stringResource(R.string.tools_lead_starting_point),
                    style = PointLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SkeletonTextLine(BigFigureStyle, 0.25f, barHeight = LeadFigureBar)
                SkeletonTextLine(DiveHubText.label, 0.5f)
                SkeletonTextLine(Body14Style, 0.4f)
            }
            SkeletonTextBlock(LeadStyle, stringResource(R.string.tools_lead_not_certain))
            SkeletonTextBlock(LeadStyle, stringResource(R.string.tools_lead_basis_dives, 1))
            Box(Modifier.defaultMinSize(minHeight = LinkTarget), contentAlignment = Alignment.CenterStart) {
                SkeletonTextLine(DiveHubText.label, 0.4f)
            }
            SkeletonTextBlock(LeadStyle, stringResource(R.string.tools_lead_dive_line, "8.0 kg", "8.0 kg", "2.00"))
        }
        Tile {
            Text(stringResource(R.string.tools_lead_adjustments), style = TileTitleStyle)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                SkeletonTextBlock(
                    Body14Style,
                    stringResource(R.string.tools_lead_cylinder_adjustment, "+1.5 kg") + " " +
                        stringResource(R.string.tools_lead_cylinder_reason),
                )
                SkeletonTextBlock(
                    Body14Style,
                    stringResource(R.string.tools_lead_water_adjustment, stringResource(R.string.water_in_sentence_salt), "+0.5 kg") +
                        " " + stringResource(R.string.tools_lead_water_reason),
                )
            }
            SkeletonTextBlock(
                LeadStyle,
                stringResource(
                    R.string.tools_lead_reserve,
                    "50 bar",
                    stringResource(R.string.tools_lead_reserve_assumed),
                ),
            )
        }
    }
}

private val LeadFigureBar = 20.dp

@Composable
private fun StartingPoint(answer: ApiDiversIdLeadEstimateGet200Response) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val unit = answer.unit
    val total = answer.total ?: return
    val range = answer.range ?: return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
        Text(stringResource(R.string.tools_lead_starting_point), style = PointLabelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                Formats.decimal(locale, total, if (unit == "lb") 0 else 1),
                modifier = Modifier.alignByBaseline(),
                style = BigFigureStyle,
            )
            Text(
                unitLabel(unit),
                modifier = Modifier.alignByBaseline().padding(start = Spacing.s1),
                style = FigureUnitStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            stringResource(
                R.string.tools_lead_range,
                amount(locale, range.low, unit),
                amount(locale, range.high, unit),
            ),
            style = DiveHubText.label,
        )
        Text(
            stringResource(R.string.tools_lead_confidence, levelName(answer.confidence)),
            style = Body14Style,
        )
    }
    LeadNote(stringResource(R.string.tools_lead_not_certain))
}

@Composable
private fun Basis(answer: ApiDiversIdLeadEstimateGet200Response, detailsComplete: Boolean, onOpenDive: (String) -> Unit) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val unit = answer.unit
    val basis = answer.basis
    val basisDives = basis?.dives
    val rule = basis?.rule
    val personalOffset = basis?.personalOffset
    val offsetFromSuits = basis?.offsetFromSuits
    when {
        basis?.kind == "dives" && basisDives != null -> {
            LeadNote(
                stringResource(R.string.tools_lead_basis_dives, basisDives.size),
                color = MaterialTheme.colorScheme.onSurface,
            )
            basisDives.forEach { dive ->
                DiveLink(dive, onOpenDive)
                LeadNote(
                    stringResource(
                        R.string.tools_lead_dive_line,
                        detail(locale, dive.carried, unit),
                        detail(locale, dive.needed, unit),
                        Formats.decimal(locale, dive.weight, 2),
                    ),
                )
            }
        }
        basis?.kind == "rule_of_thumb" && rule != null -> {
            LeadNote(
                stringResource(
                    if (detailsComplete) R.string.tools_lead_basis_rule else R.string.tools_lead_basis_rule_syncing,
                    amount(locale, rule, unit),
                ),
            )
            if (personalOffset != null && offsetFromSuits != null) {
                LeadNote(
                    context.resources.getQuantityString(
                        R.plurals.tools_lead_basis_offset,
                        offsetFromSuits,
                        signed(locale, personalOffset, unit),
                        offsetFromSuits,
                    ),
                )
            }
        }
    }
}

@Composable
private fun DiveLink(dive: ApiDiversIdLeadEstimateGet200ResponseBasisDivesItem, onOpenDive: (String) -> Unit) {
    val number = dive.number
    val label = if (number != null) {
        stringResource(R.string.tools_lead_dive_label, number, dayDate(dive.startsAt))
    } else {
        dayDate(dive.startsAt)
    }
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .defaultMinSize(minHeight = LinkTarget)
            .clickable(role = Role.Button) { onOpenDive(dive.diveId) }
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.s1 + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = DiveHubText.label.copy(textDecoration = TextDecoration.Underline),
            color = accent,
        )
        DiveHubIcon(
            icon = R.drawable.ic_chevron_right,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(LinkIcon),
        )
    }
}

@Composable
private fun AdjustmentsTile(answer: ApiDiversIdLeadEstimateGet200Response, imperial: Boolean) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val unit = answer.unit
    Tile {
        Text(stringResource(R.string.tools_lead_adjustments), style = TileTitleStyle)
        if (answer.adjustments.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                answer.adjustments.forEach { adjustment ->
                    Text(adjustmentText(adjustment, unit, locale, context), style = Body14Style)
                }
            }
        }
        LeadNote(
            stringResource(
                R.string.tools_lead_reserve,
                Formats.pressure(context, answer.reserve.bar, locale, imperial),
                stringResource(if (answer.reserve.fromDives) R.string.tools_lead_reserve_dives else R.string.tools_lead_reserve_assumed),
            ),
        )
    }
}

@Composable
private fun adjustmentText(
    adjustment: ApiDiversIdLeadEstimateGet200ResponseAdjustmentsItem,
    unit: String,
    locale: Locale,
    context: android.content.Context,
): String = when (adjustment.kind) {
    "cylinder" -> context.getString(R.string.tools_lead_cylinder_adjustment, signed(locale, adjustment.amount, unit)) + " " +
        context.getString(R.string.tools_lead_cylinder_reason)
    "water" -> context.getString(
        R.string.tools_lead_water_adjustment,
        waterInSentence(adjustment.water ?: ""),
        signed(locale, adjustment.amount, unit),
    ) + " " + context.getString(R.string.tools_lead_water_reason)
    else -> context.getString(R.string.tools_lead_offset_adjustment, signed(locale, adjustment.amount, unit)) + " " +
        context.getString(R.string.tools_lead_offset_reason)
}

@Composable
private fun MissingTile(answer: ApiDiversIdLeadEstimateGet200Response, skipBodyWeight: Boolean) {
    val context = LocalContext.current
    val shown = if (skipBodyWeight) answer.missing.filter { it.kind != "body_weight" } else answer.missing
    if (shown.isEmpty()) return
    Tile {
        Text(stringResource(R.string.tools_lead_missing), style = TileTitleStyle)
        shown.forEach { item ->
            val (text, level) = missingNotice(item, context)
            Notice(text = "", title = text, level = level)
        }
    }
}

@Composable
private fun missingNotice(
    item: ApiDiversIdLeadEstimateGet200ResponseMissingItem,
    context: android.content.Context,
): Pair<String, NoticeLevel> = when (item.kind) {
    "body_weight" -> context.getString(R.string.tools_lead_missing_body_weight) to NoticeLevel.Info
    "cylinder_material" -> if (item.planned == true) {
        context.getString(R.string.tools_lead_missing_material_planned) to NoticeLevel.Warning
    } else {
        val count = item.diveIds?.size ?: 0
        context.resources.getQuantityString(R.plurals.tools_lead_missing_material_dives, count, count) to NoticeLevel.Warning
    }
    "cylinder" -> {
        val count = item.diveIds?.size ?: 0
        context.resources.getQuantityString(R.plurals.tools_lead_missing_cylinder, count, count) to NoticeLevel.Warning
    }
    "suit_thickness" -> context.getString(R.string.tools_lead_missing_thickness) to NoticeLevel.Info
    else -> context.getString(R.string.tools_lead_missing_undergarment) to NoticeLevel.Info
}

@Composable
private fun WeightCheckTile(answer: ApiDiversIdLeadEstimateGet200Response?, imperial: Boolean) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val reserveBar = answer?.weightCheck?.reserveBar ?: 50.0
    Tile {
        Text(stringResource(R.string.tools_lead_check), style = TileTitleStyle)
        LeadNote(stringResource(R.string.tools_lead_check_intro))
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            StepRow(1, stringResource(R.string.tools_lead_step_eye))
            StepRow(
                2,
                stringResource(
                    R.string.tools_lead_step_neutral,
                    Formats.pressure(context, reserveBar, locale, imperial),
                ),
            )
        }
    }
}

@Composable
private fun StepRow(number: Int, text: String) {
    val density = LocalDensity.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .size(StepSize)
                .clip(CircleShape)
                .border(StepBorder, MaterialTheme.colorScheme.outline, CircleShape)
                .semantics(mergeDescendants = true) {},
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(StepMaxFontScale)),
            ) {
                Text(
                    number.toString(),
                    style = DiveHubText.metaStrong,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(text, modifier = Modifier.weight(1f), style = Body14Style)
    }
}

@Composable
private fun SyncStatusLine(syncedAt: String?, profilesComplete: Boolean, detailsComplete: Boolean) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val pattern = stringResource(R.string.tools_date_pattern)
    val text = if (syncedAt != null) {
        stringResource(R.string.tools_synced_at, formatSyncTime(syncedAt, locale, pattern))
    } else {
        stringResource(R.string.tools_not_synced)
    }
    val markers = buildList {
        if (!detailsComplete) add(stringResource(R.string.tools_details_syncing))
        if (!profilesComplete) add(stringResource(R.string.tools_profiles_syncing))
    }
    Text(
        if (markers.isEmpty()) text else "$text ${markers.joinToString(" ")}",
        style = DiveHubText.meta,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun leadWaterName(water: SiteWaterType): String = stringResource(
    when (water) {
        SiteWaterType.fresh -> R.string.water_fresh
        SiteWaterType.brackish -> R.string.water_brackish
        SiteWaterType.salt -> R.string.water_salt
    },
)

@Composable
private fun suitName(suit: SuitType): String = stringResource(
    when (suit) {
        SuitType.none -> R.string.tools_suit_none
        SuitType.skin -> R.string.tools_suit_skin
        SuitType.wetsuit -> R.string.tools_suit_wetsuit
        SuitType.semidry -> R.string.tools_suit_semidry
        SuitType.drysuit -> R.string.tools_suit_drysuit
    },
)

@Composable
private fun undergarmentName(undergarment: SuitUndergarment?): String = stringResource(
    when (undergarment) {
        SuitUndergarment.light -> R.string.tools_undergarment_light
        SuitUndergarment.medium -> R.string.tools_undergarment_medium
        SuitUndergarment.heavy -> R.string.tools_undergarment_heavy
        null -> R.string.tools_lead_not_said
    },
)

@Composable
private fun hoodName(hood: Boolean?): String = stringResource(
    when (hood) {
        true -> R.string.tools_lead_hood_yes
        false -> R.string.tools_lead_hood_no
        null -> R.string.tools_lead_not_said
    },
)

@Composable
private fun materialName(material: CylinderMaterial?): String = stringResource(
    when (material) {
        CylinderMaterial.aluminium -> R.string.tools_material_aluminium
        CylinderMaterial.steel -> R.string.tools_material_steel
        CylinderMaterial.carbon -> R.string.tools_material_carbon
        null -> R.string.tools_lead_not_said
    },
)

@Composable
private fun levelName(level: String): String = stringResource(
    when (level) {
        "high" -> R.string.tools_lead_level_high
        "medium" -> R.string.tools_lead_level_medium
        else -> R.string.tools_lead_level_low
    },
)

/** Amounts are already in the answer's unit and rounded: show them, never convert again. */
private fun amount(locale: Locale, value: Double, unit: String): String =
    "${Formats.decimal(locale, value, if (unit == "lb") 0 else 1)} ${unitLabel(unit)}"

private fun detail(locale: Locale, value: Double, unit: String): String =
    "${Formats.decimal(locale, value, 1)} ${unitLabel(unit)}"

private fun signed(locale: Locale, value: Double, unit: String): String {
    val sign = when {
        value > 0 -> "+"
        value < 0 -> "−"
        else -> ""
    }
    return "$sign${detail(locale, kotlin.math.abs(value), unit)}"
}

private fun unitLabel(unit: String): String = if (unit == "lb") "lb" else "kg"
