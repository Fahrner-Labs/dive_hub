package dev.divehub.android.ui.tools

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTopBar
import dev.divehub.android.ui.Formats
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.Badge
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.FactRow
import dev.divehub.android.ui.components.FilterChip
import dev.divehub.android.ui.components.LocalButtonEndEdge
import dev.divehub.android.ui.components.LocalButtonStartEdge
import dev.divehub.android.ui.components.QuietButtonStartInset
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.NumberField as KitNumberField
import dev.divehub.android.ui.components.Radius
import dev.divehub.android.ui.components.Skeleton
import dev.divehub.android.ui.components.SkeletonBar
import dev.divehub.android.ui.components.SkeletonFactRow
import dev.divehub.android.ui.components.SkeletonTextBlock
import dev.divehub.android.ui.components.SkeletonTextLine
import dev.divehub.android.ui.components.TextField as KitTextField
import dev.divehub.android.ui.components.Tile
import dev.divehub.android.ui.components.TileTitleStyle
import dev.divehub.android.ui.components.noticeIconSize
import dev.divehub.android.ui.components.setLiveRegion
import dev.divehub.android.ui.formatSyncTime
import dev.divehub.api.models.ApiToolsGasPlanPost200Response
import dev.divehub.api.models.ApiToolsGasPlanPost200ResponseDiversItem
import dev.divehub.shared.planning.ASCENT_RATE_M_PER_MIN
import dev.divehub.shared.planning.DESCENT_RATE_M_PER_MIN
import dev.divehub.shared.planning.PlanningSacSource
import dev.divehub.shared.planning.PlanningWater
import dev.divehub.shared.tools.MAX_PLAN_LEVELS
import dev.divehub.shared.tools.RULE_ASCENT_PRESSURE
import dev.divehub.shared.tools.RULE_HALVES
import dev.divehub.shared.tools.RULE_RESERVE
import dev.divehub.shared.tools.RULE_ROCK_BOTTOM
import dev.divehub.shared.tools.RULE_SIXTHS
import dev.divehub.shared.tools.RULE_THIRDS
import dev.divehub.shared.tools.ToolDiverSource
import dev.divehub.shared.tools.ToolsError
import dev.divehub.shared.tools.depthFromDisplay
import dev.divehub.shared.tools.depthIn
import java.util.Locale
import kotlin.math.floor

/** The answer region of the gas plan; its skeleton and its loaded form share the tag so a test compares their bounds. */
internal const val GasPlanAnswerTag = "tools-plan-answer"

private val ToolGutter = 14.dp
private val ToolGap = 14.dp
private val ToolBottom = 24.dp
private val GridMinColumn = 130.dp
private val FactIconSize = 16.dp

private val FieldLabelStyle: TextStyle = DiveHubText.label.copy(fontSize = 13.sp, lineHeight = 17.sp)
private val PlanRuleOrder = listOf(
    RULE_HALVES,
    RULE_THIRDS,
    RULE_SIXTHS,
    RULE_ROCK_BOTTOM,
    RULE_RESERVE,
    RULE_ASCENT_PRESSURE,
)

/** The gas plan route; it reads the synced store once so a Diver's planning SAC is there before the first keystroke. */
@Composable
fun GasPlanRoute(
    viewModel: GasPlanViewModel,
    units: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val imperial = Formats.imperial(units, locale)
    LaunchedEffect(Unit) { viewModel.start(imperial) }
    LaunchedEffect(imperial) { viewModel.setUnits(imperial) }
    GasPlanScreen(
        state = state,
        imperial = imperial,
        onBack = onBack,
        onChange = viewModel::update,
        onAddLevel = viewModel::addLevel,
        onRemoveLevel = viewModel::removeLevel,
        onAddDiver = viewModel::addDiver,
        onAddGuest = viewModel::addGuest,
        onRemoveDiver = viewModel::removeDiver,
        onReload = viewModel::reload,
    )
}

/**
 * A gas plan for one Diver or a group, fully offline (FAH-275; ADR 0033), rebuilt from the kit and the approved F5
 * frame (FAH-768, A-17). The plan inputs come first, the answer directly under them and the assumptions last; the
 * screen draws only [state], so its contract-visible states have screenshot tests.
 */
@Composable
fun GasPlanScreen(
    state: GasPlanUiState,
    imperial: Boolean,
    onBack: () -> Unit,
    onChange: ((GasPlanInputs) -> GasPlanInputs) -> Unit,
    onAddLevel: () -> Unit,
    onRemoveLevel: (Int) -> Unit,
    onAddDiver: (ToolDiverSource) -> Unit,
    onAddGuest: () -> Unit,
    onRemoveDiver: (Int) -> Unit,
    onReload: () -> Unit,
) {
    Scaffold(
        topBar = {
            DiveHubTopBar(
                title = stringResource(R.string.tools_plan_title),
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
                .padding(start = ToolGutter, end = ToolGutter, top = Spacing.s1, bottom = ToolBottom),
            verticalArrangement = Arrangement.spacedBy(ToolGap),
        ) {
            Notice(
                text = "",
                title = stringResource(R.string.tools_notice),
                level = NoticeLevel.Info,
            )
            PlanInputsTile(
                state = state,
                imperial = imperial,
                onChange = onChange,
                onAddLevel = onAddLevel,
                onRemoveLevel = onRemoveLevel,
                onAddDiver = onAddDiver,
                onAddGuest = onAddGuest,
                onRemoveDiver = onRemoveDiver,
            )
            Skeleton(
                loading = state.loading,
                modifier = Modifier.fillMaxWidth().testTag(GasPlanAnswerTag),
                skeleton = { PlanLoadingTile() },
                content = {
                    Column(verticalArrangement = Arrangement.spacedBy(ToolGap)) {
                        PlanAnswer(state, imperial, onReload)
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanInputsTile(
    state: GasPlanUiState,
    imperial: Boolean,
    onChange: ((GasPlanInputs) -> GasPlanInputs) -> Unit,
    onAddLevel: () -> Unit,
    onRemoveLevel: (Int) -> Unit,
    onAddDiver: (ToolDiverSource) -> Unit,
    onAddGuest: () -> Unit,
    onRemoveDiver: (Int) -> Unit,
) {
    val inputs = state.inputs
    Tile {
        Text(stringResource(R.string.tools_plan_inputs_title), style = TileTitleStyle)
        LeadNote(stringResource(R.string.tools_plan_lead))
        KitNumberField(
            value = inputs.o2,
            label = stringResource(R.string.tools_plan_mix),
            unit = stringResource(R.string.tools_unit_percent),
            modifier = Modifier.fillMaxWidth(),
            help = stringResource(R.string.tools_plan_mix_hint),
            onValueChange = { value -> onChange { it.copy(o2 = value) } },
        )
        ChoiceGroup(label = stringResource(R.string.tools_gas_rule)) {
            val selected = inputs.rule ?: RULE_ROCK_BOTTOM
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                PlanRuleOrder.forEach { rule ->
                    FilterChip(
                        label = planRuleName(rule),
                        selected = selected == rule,
                        onClick = {
                            onChange { it.copy(rule = rule.takeUnless { name -> name == RULE_ROCK_BOTTOM }, bar = "") }
                        },
                    )
                }
            }
        }
        if (inputs.rule == RULE_RESERVE || inputs.rule == RULE_ASCENT_PRESSURE) {
            KitNumberField(
                value = inputs.bar,
                label = stringResource(
                    if (inputs.rule == RULE_RESERVE) R.string.tools_rule_bar_reserve else R.string.tools_rule_bar_ascent,
                ),
                unit = pressureUnit(imperial),
                modifier = Modifier.fillMaxWidth(),
                onValueChange = { value -> onChange { it.copy(bar = value) } },
            )
        }
        Text(stringResource(R.string.tools_plan_levels), style = DiveHubText.label)
        inputs.levels.forEachIndexed { index, level ->
            InsetBlock {
                RemovableHeader(
                    title = stringResource(R.string.tools_plan_level_n, index + 1),
                    onRemove = { onRemoveLevel(index) },
                    onClickLabel = stringResource(R.string.tools_plan_remove_level, index + 1),
                )
                TwoUp(
                    first = {
                        KitNumberField(
                            value = level.depth,
                            label = stringResource(R.string.tools_depth),
                            unit = depthUnit(imperial),
                            modifier = Modifier.fillMaxWidth(),
                            onValueChange = { value ->
                                onChange { it.copy(levels = it.levels.mapIndexed { i, row -> if (i == index) row.copy(depth = value) else row }) }
                            },
                        )
                    },
                    second = {
                        KitNumberField(
                            value = level.minutes,
                            label = stringResource(R.string.tools_plan_time),
                            unit = stringResource(R.string.tools_plan_unit_minutes),
                            modifier = Modifier.fillMaxWidth(),
                            help = if (index == 0) stringResource(R.string.tools_plan_time_hint) else null,
                            onValueChange = { value ->
                                onChange { it.copy(levels = it.levels.mapIndexed { i, row -> if (i == index) row.copy(minutes = value) else row }) }
                            },
                        )
                    },
                )
            }
        }
        if (inputs.levels.size < MAX_PLAN_LEVELS) {
            CompositionLocalProvider(
                LocalButtonStartEdge provides true,
                LocalButtonEndEdge provides true,
            ) {
                Button(
                    text = stringResource(R.string.tools_plan_add_level),
                    onClick = onAddLevel,
                    modifier = Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Secondary,
                    icon = R.drawable.ic_plus,
                )
            }
        }
        Text(stringResource(R.string.tools_plan_divers), style = DiveHubText.label)
        inputs.divers.forEachIndexed { index, diver ->
            PlanDiverBlock(index, diver, state, imperial, onChange, onRemoveDiver)
        }
        // FAH-1027: the picker slot is held (hint as real text, a 56 dp row) so the controls under it never move.
        LeadNote(stringResource(R.string.tools_plan_pick))
        Skeleton(
            loading = state.loading,
            modifier = Modifier.fillMaxWidth(),
            skeleton = { PickerSkeletonRow() },
            content = { PickerRow(state, inputs, onAddDiver) },
        )
        CompositionLocalProvider(
            LocalButtonStartEdge provides true,
            LocalButtonEndEdge provides true,
        ) {
            Button(
                text = stringResource(R.string.tools_plan_add_guest),
                onClick = onAddGuest,
                modifier = Modifier.fillMaxWidth(),
                variant = ButtonVariant.Secondary,
                icon = R.drawable.ic_plus,
            )
        }
        // FAH-1004: the notice waits for the store read (it says there are none) and sits below the controls it
        // explains, so its arrival moves only what is under "Add a guest".
        if (!state.loading && state.storeError == null && state.knownDivers.isEmpty()) {
            Notice(
                text = stringResource(R.string.tools_plan_no_divers_body),
                title = stringResource(R.string.tools_plan_no_divers_title),
                level = NoticeLevel.Info,
            )
        }
        TwoUp(
            first = {
                KitNumberField(
                    value = inputs.descentRate,
                    label = stringResource(R.string.tools_plan_descent_rate, rateUnit(imperial)),
                    unit = "",
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = defaultRateHint(DESCENT_RATE_M_PER_MIN, imperial),
                    onValueChange = { value -> onChange { it.copy(descentRate = value) } },
                )
            },
            second = {
                KitNumberField(
                    value = inputs.ascentRate,
                    label = stringResource(R.string.tools_plan_ascent_rate, rateUnit(imperial)),
                    unit = "",
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = defaultRateHint(ASCENT_RATE_M_PER_MIN, imperial),
                    onValueChange = { value -> onChange { it.copy(ascentRate = value) } },
                )
            },
        )
        Text(stringResource(R.string.tools_settings_title), style = DiveHubText.label)
        ChoiceGroup(stringResource(R.string.tools_water)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                listOf(PlanningWater.fresh, PlanningWater.salt, PlanningWater.en13319).forEach { water ->
                    FilterChip(
                        label = planWaterName(water),
                        selected = inputs.water == water,
                        onClick = { onChange { it.copy(water = water) } },
                    )
                }
            }
        }
        KitNumberField(
            value = inputs.altitude,
            label = stringResource(R.string.tools_altitude),
            unit = depthUnit(imperial),
            modifier = Modifier.fillMaxWidth(),
            onValueChange = { value -> onChange { it.copy(altitude = value) } },
        )
        KitNumberField(
            value = inputs.ppo2Contingency,
            label = stringResource(R.string.tools_ppo2_contingency),
            unit = stringResource(R.string.tools_unit_pressure_metric),
            modifier = Modifier.fillMaxWidth(),
            onValueChange = { value -> onChange { it.copy(ppo2Contingency = value) } },
        )
    }
}

@Composable
private fun PlanDiverBlock(
    index: Int,
    diver: GasPlanDiverInput,
    state: GasPlanUiState,
    imperial: Boolean,
    onChange: ((GasPlanInputs) -> GasPlanInputs) -> Unit,
    onRemove: (Int) -> Unit,
) {
    val synced = diver.diverId?.let { id -> state.knownDivers.firstOrNull { it.id == id } }
    val fallbackName = stringResource(R.string.tools_plan_diver_n, index + 1)
    val name = diver.name.ifBlank { fallbackName }
    InsetBlock {
        RemovableHeader(
            title = stringResource(R.string.tools_plan_diver_n, index + 1),
            onRemove = { onRemove(index) },
            onClickLabel = stringResource(R.string.tools_plan_remove_diver, name),
        )
        KitTextField(
            value = diver.name,
            label = stringResource(R.string.tools_plan_name),
            modifier = Modifier.fillMaxWidth(),
            onValueChange = { value ->
                onChange { it.copy(divers = it.divers.mapIndexed { i, row -> if (i == index) row.copy(name = value) else row }) }
            },
        )
        TwoUp(
            first = {
                KitNumberField(
                    value = diver.volume,
                    label = stringResource(R.string.tools_volume),
                    unit = stringResource(R.string.tools_unit_litres),
                    modifier = Modifier.fillMaxWidth(),
                    onValueChange = { value ->
                        onChange { it.copy(divers = it.divers.mapIndexed { i, row -> if (i == index) row.copy(volume = value) else row }) }
                    },
                )
            },
            second = {
                KitNumberField(
                    value = diver.pressure,
                    label = stringResource(R.string.tools_start_pressure),
                    unit = pressureUnit(imperial),
                    modifier = Modifier.fillMaxWidth(),
                    onValueChange = { value ->
                        onChange { it.copy(divers = it.divers.mapIndexed { i, row -> if (i == index) row.copy(pressure = value) else row }) }
                    },
                )
            },
        )
        KitNumberField(
            value = diver.sac,
            label = stringResource(R.string.tools_plan_gas_use),
            unit = stringResource(R.string.tools_unit_sac),
            modifier = Modifier.fillMaxWidth(),
            help = when {
                synced == null -> stringResource(R.string.tools_plan_sac_guest)
                synced.planningSac?.source == PlanningSacSource.logbook -> stringResource(R.string.tools_plan_sac_logbook)
                synced.planningSac != null -> stringResource(R.string.tools_plan_sac_default)
                synced.isOwn -> stringResource(R.string.tools_plan_sac_no_dives)
                else -> stringResource(R.string.tools_plan_sac_other)
            },
            onValueChange = { value ->
                onChange { it.copy(divers = it.divers.mapIndexed { i, row -> if (i == index) row.copy(sac = value) else row }) }
            },
        )
    }
}

@Composable
internal fun RemovableHeader(title: String, onRemove: () -> Unit, onClickLabel: String) {
    // The title keeps its whole width and the button drops below it when both do not fit (FAH-1045). Wrapped, the
    // button's icon starts on the title's start edge and its 48 dp target sits right under the title (FAH-1049);
    // on one line the title is at the start and the button at the end, both centred vertically.
    Layout(
        content = {
            Text(title, style = DiveHubText.label)
            RemoveButton(onClick = onRemove, onClickLabel = onClickLabel)
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val text = measurables[0].measure(loose)
        val button = measurables[1].measure(loose)
        val width = constraints.maxWidth
        val oneLine = text.width + button.width <= width
        val inset = QuietButtonStartInset.roundToPx()
        val height = if (oneLine) maxOf(text.height, button.height) else text.height + button.height
        layout(width, height) {
            if (oneLine) {
                text.placeRelative(0, Alignment.CenterVertically.align(text.height, height))
                button.placeRelative(width - button.width, Alignment.CenterVertically.align(button.height, height))
            } else {
                text.placeRelative(0, 0)
                button.placeRelative(-inset, text.height)
            }
        }
    }
}

@Composable
internal fun RemoveButton(onClick: () -> Unit, onClickLabel: String) {
    Button(
        text = stringResource(R.string.tools_plan_remove_short),
        onClick = onClick,
        variant = ButtonVariant.Quiet,
        small = true,
        icon = R.drawable.ic_trash,
        onClickLabel = onClickLabel,
    )
}

/**
 * The skeleton of the default plan's answer (FAH-1004): the tiles a plan that fits shows for one level and one Diver,
 * with the real titles, the real [FactRow]s and static sentences, and a bar in every value slot or sentence, so the
 * answer region is as tall as the loaded one and nothing below it jumps. A plan with more levels or Divers, or a
 * notice, is taller; the default plan is what the skeleton matches.
 */
@Composable
private fun PlanLoadingTile() {
    val diver = stringResource(R.string.tools_plan_diver_n, 1)
    Column(verticalArrangement = Arrangement.spacedBy(ToolGap)) {
        Tile {
            Text(stringResource(R.string.tools_plan_result_caption), style = TileTitleStyle)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                Spacer(Modifier.size(noticeIconSize()))
                Box(Modifier.weight(1f)) {
                    SkeletonTextBlock(DiveHubText.bodyStrong, stringResource(R.string.tools_plan_fits_until, 20))
                }
            }
            Notice(text = "", title = stringResource(R.string.tools_plan_no_ndl), level = NoticeLevel.Info)
            SkeletonTextBlock(LeadStyle, stringResource(R.string.tools_plan_briefing, diver))
        }
        Tile {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { SkeletonTextLine(DiveHubText.label, 0.3f) }
                Box(Modifier.alpha(0f).clearAndSetSemantics {}) { Badge(stringResource(R.string.tools_plan_controls)) }
            }
            listOf(
                R.string.tools_plan_col_gas,
                R.string.tools_plan_col_end,
                R.string.tools_plan_col_rock_bottom,
                R.string.tools_plan_col_ascend,
                R.string.tools_plan_col_margin,
            ).forEachIndexed { index, label -> SkeletonFactRow(stringResource(label), showTopDivider = index > 0) }
        }
        Tile {
            Text(stringResource(R.string.tools_plan_segments_title), style = TileTitleStyle)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                repeat(PlanSkeletonSegments) {
                    SkeletonTextBlock(
                        LeadStyle,
                        stringResource(
                            R.string.tools_plan_segment_line,
                            stringResource(R.string.tools_plan_move, stringResource(R.string.tools_plan_segment_descent), "0 m", "30 m"),
                            "1.5",
                            1,
                        ),
                    )
                }
            }
        }
        Tile {
            Text(stringResource(R.string.tools_assumptions), style = TileTitleStyle)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                SkeletonTextBlock(LeadStyle, stringResource(R.string.tools_plan_assumed_air, source("default")))
                SkeletonTextBlock(
                    LeadStyle,
                    LocalContext.current.resources.getQuantityString(
                        R.plurals.tools_plan_assumed_sac_based, 12, stringResource(R.string.tools_plan_col_diver), "16.0", source("logbook"), 12,
                    ),
                )
                SkeletonTextBlock(
                    LeadStyle,
                    stringResource(R.string.tools_assumed_water, stringResource(R.string.water_in_sentence_salt), source("default")),
                )
                SkeletonTextBlock(LeadStyle, stringResource(R.string.tools_assumed_no_altitude))
                SkeletonTextBlock(
                    LeadStyle,
                    stringResource(R.string.tools_assumed_rule, stringResource(R.string.tools_rule_rock_bottom), source("default")),
                )
                SkeletonTextBlock(
                    LeadStyle,
                    stringResource(
                        R.string.tools_plan_assumed_rates,
                        "18", stringResource(R.string.tools_plan_unit_rate_metric), source("default"),
                        "9", stringResource(R.string.tools_plan_unit_rate_metric), source("default"),
                    ),
                )
                LeadNote(stringResource(R.string.tools_plan_assumed_model))
            }
        }
        SkeletonTextBlock(LeadStyle, stringResource(R.string.tools_synced_at, "18 Nov 2026, 09:00"))
        Tile {
            Text(stringResource(R.string.tools_rule_title), style = TileTitleStyle)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                LeadNote(stringResource(R.string.tools_plan_rule_rock_bottom_about))
                LeadNote(stringResource(R.string.tools_plan_rule_rock_bottom_limits))
                LeadNote(stringResource(R.string.tools_rule_rock_bottom_always))
            }
        }
        LeadNote(stringResource(R.string.tools_flying))
        LeadNote(stringResource(R.string.tools_estimate_short))
    }
}

/** The segments of the default plan: descent, the level, ascent, the safety stop and the final ascent. */
private const val PlanSkeletonSegments = 5

@Composable
private fun PlanAnswer(
    state: GasPlanUiState,
    imperial: Boolean,
    onReload: () -> Unit,
) {
    when {
        state.storeError != null -> StoreErrorBlock(onReload)
        state.error != null -> Tile {
            Text(stringResource(R.string.tools_plan_result_caption), style = TileTitleStyle)
            Notice(
                text = toolErrorMessage(state.error),
                level = NoticeLevel.Danger,
                announce = true,
            )
        }
        state.answer == null -> Tile {
            Text(stringResource(R.string.tools_plan_result_caption), style = TileTitleStyle)
            LeadNote(stringResource(R.string.tools_plan_empty))
        }
        state.answer.status == "outside_limits" -> PlanOutside(state.answer, state.inputs, imperial)
        else -> PlanResult(state, state.answer, imperial)
    }
}

@Composable
private fun PlanOutside(
    answer: ApiToolsGasPlanPost200Response,
    inputs: GasPlanInputs,
    imperial: Boolean,
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val levels = inputs.levels.mapNotNull { level ->
        val depth = level.depth.trim().toDoubleOrNull() ?: return@mapNotNull null
        depthFromDisplay(depth, imperial)
    }
    val depth = answer.levelIndex?.let { levels.getOrNull(it) }
    Tile {
        Text(stringResource(R.string.tools_plan_result_caption), style = TileTitleStyle)
        Notice(
            text = stringResource(
                when (answer.reason) {
                    "mod" -> R.string.tools_plan_outside_mod
                    "gas" -> R.string.tools_plan_outside_gas
                    else -> R.string.tools_plan_outside_depth
                },
                depth?.let { Formats.depth(context, it, locale, imperial) } ?: "",
            ),
            title = stringResource(R.string.tools_plan_no_plan),
            level = NoticeLevel.Danger,
            loud = true,
            announce = true,
        )
    }
}

@Composable
private fun PlanResult(state: GasPlanUiState, answer: ApiToolsGasPlanPost200Response, imperial: Boolean) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val datePattern = stringResource(R.string.tools_date_pattern)
    val levels = state.inputs.levels.mapNotNull { level ->
        val depth = level.depth.trim().toDoubleOrNull() ?: return@mapNotNull null
        depthFromDisplay(depth, imperial)
    }
    val controlling = answer.divers?.getOrNull(answer.controllingIndex ?: 0)
    val anyRecent = answer.divers.orEmpty().any { it.recentDiveEndedAt != null }
    val anyBelow = answer.divers.orEmpty().any { it.belowRockBottom }
    val turn = answer.divers.orEmpty().any { it.turnPressureBar != null }
    val controllingName = controlling?.name?.takeIf { it.isNotBlank() }
        ?: context.getString(R.string.tools_plan_diver_n, (answer.controllingIndex ?: 0) + 1)

    Tile {
        Text(stringResource(R.string.tools_plan_result_caption), style = TileTitleStyle)
        when {
            answer.fits == false -> Notice(
                text = stringResource(
                    R.string.tools_plan_leave_by,
                    levels.lastOrNull()?.let { Formats.depth(context, it, locale, imperial) } ?: "",
                    Math.max(0, floor(answer.leaveLastLevelAtMinute ?: 0.0).toInt()),
                ),
                title = stringResource(R.string.tools_plan_does_not_fit),
                level = NoticeLevel.Danger,
                loud = true,
                announce = true,
            )
            anyBelow -> Notice(
                text = stringResource(R.string.tools_plan_below_rock_bottom),
                title = stringResource(R.string.tools_plan_below_rock_bottom_title),
                level = NoticeLevel.Warning,
                announce = true,
            )
            else -> GoodLine(
                stringResource(
                    R.string.tools_plan_fits_until,
                    Math.max(0, floor(answer.leaveLastLevelAtMinute ?: 0.0).toInt()),
                ),
            )
        }
        if (answer.fits == false && anyBelow) {
            Notice(
                text = stringResource(R.string.tools_plan_below_rock_bottom),
                title = stringResource(R.string.tools_plan_below_rock_bottom_title),
                level = NoticeLevel.Warning,
            )
        }
        if (anyRecent) {
            Notice(
                text = "",
                title = stringResource(R.string.tools_plan_recent),
                level = NoticeLevel.Warning,
            )
        }
        Notice(
            text = "",
            title = stringResource(R.string.tools_plan_no_ndl),
            level = NoticeLevel.Info,
        )
        LeadNote(
            stringResource(
                if (turn) R.string.tools_plan_briefing_turn else R.string.tools_plan_briefing,
                controllingName,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
    answer.divers.orEmpty().forEachIndexed { index, diver ->
        PlanDiverResult(index, diver, turn, imperial, locale)
    }
    if (levels.size > 1 && controlling != null) {
        val perLevel = controlling.rockBottom.mapIndexedNotNull { index, point ->
            val depth = levels.getOrNull(index) ?: return@mapIndexedNotNull null
            "${Formats.depth(context, depth, locale, imperial)}: ${Formats.pressure(context, point.pressureBar, locale, imperial)}"
        }
        if (perLevel.isNotEmpty()) {
            LeadNote(stringResource(R.string.tools_plan_rock_bottom_levels, perLevel.joinToString(", ")))
        }
    }
    answer.segments.orEmpty().let { segments ->
        if (segments.isNotEmpty()) {
            Tile {
                Text(stringResource(R.string.tools_plan_segments_title), style = TileTitleStyle)
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                    var runTime = 0.0
                    segments.forEach { segment ->
                        runTime += segment.minutes
                        val place = when (segment.kind) {
                            "level" -> stringResource(
                                R.string.tools_plan_level_at,
                                Formats.depth(context, segment.depthM, locale, imperial),
                            )
                            else -> stringResource(
                                R.string.tools_plan_move,
                                stringResource(segmentName(segment.kind)),
                                Formats.depth(context, segment.fromDepthM, locale, imperial),
                                Formats.depth(context, segment.depthM, locale, imperial),
                            )
                        }
                        LeadNote(
                            stringResource(
                                R.string.tools_plan_segment_line,
                                place,
                                Formats.decimal(locale, segment.minutes, 1),
                                Math.max(0, floor(runTime).toInt()),
                            ),
                        )
                    }
                }
            }
        }
    }
    Tile {
        Text(stringResource(R.string.tools_assumptions), style = TileTitleStyle)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            PlanAssumptionLines(state, answer, imperial, locale)
        }
    }
    if (state.syncedAt != null) {
        LeadNote(stringResource(R.string.tools_synced_at, formatSyncTime(state.syncedAt, locale, datePattern)))
    }
    Tile {
        Text(stringResource(R.string.tools_rule_title), style = TileTitleStyle)
        val rule = answer.used.gasRule.value.kind
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            LeadNote(
                stringResource(
                    when (rule) {
                        RULE_RESERVE -> R.string.tools_plan_rule_reserve_about
                        RULE_ASCENT_PRESSURE -> R.string.tools_plan_rule_ascent_about
                        RULE_HALVES -> R.string.tools_plan_rule_halves_about
                        RULE_THIRDS -> R.string.tools_plan_rule_thirds_about
                        RULE_SIXTHS -> R.string.tools_plan_rule_sixths_about
                        else -> R.string.tools_plan_rule_rock_bottom_about
                    },
                ),
            )
            LeadNote(
                stringResource(
                    when (rule) {
                        RULE_RESERVE -> R.string.tools_plan_rule_reserve_limits
                        RULE_ASCENT_PRESSURE -> R.string.tools_plan_rule_ascent_limits
                        RULE_HALVES -> R.string.tools_plan_rule_halves_limits
                        RULE_THIRDS, RULE_SIXTHS -> R.string.tools_plan_rule_overhead_limits
                        else -> R.string.tools_plan_rule_rock_bottom_limits
                    },
                ),
            )
            LeadNote(stringResource(R.string.tools_rule_rock_bottom_always))
        }
    }
    LeadNote(stringResource(R.string.tools_flying))
    LeadNote(stringResource(R.string.tools_estimate_short))
}

@Composable
private fun PlanAssumptionLines(
    state: GasPlanUiState,
    answer: ApiToolsGasPlanPost200Response,
    imperial: Boolean,
    locale: Locale,
) {
    val context = LocalContext.current
    val mix = answer.gas.o2
    LeadNote(
        if (mix == 21.0) {
            stringResource(R.string.tools_plan_assumed_air, source(if (state.inputs.o2.isBlank()) "default" else "request"))
        } else {
            stringResource(
                R.string.tools_plan_assumed_nitrox,
                Formats.decimal(locale, mix, 0),
                source(if (state.inputs.o2.isBlank()) "default" else "request"),
            )
        },
    )
    answer.divers.orEmpty().forEachIndexed { index, diver ->
        val sac = diver.sacLpm
        val basedOn = sac.basedOn
        val name = diver.name.ifBlank { context.getString(R.string.tools_plan_diver_n, index + 1) }
        LeadNote(
            if (basedOn != null) {
                context.resources.getQuantityString(
                    R.plurals.tools_plan_assumed_sac_based,
                    basedOn,
                    name,
                    Formats.decimal(locale, sac.value, 1),
                    source(sac.source),
                    basedOn,
                )
            } else {
                context.getString(
                    R.string.tools_plan_assumed_sac,
                    name,
                    Formats.decimal(locale, sac.value, 1),
                    source(sac.source),
                )
            },
        )
    }
    LeadNote(
        stringResource(
            R.string.tools_assumed_water,
            waterInSentence(answer.used.water.value),
            source(answer.used.water.source),
        ),
    )
    val altitude = answer.used.altitudeM
    LeadNote(
        if (altitude.source == "default" && altitude.value == 0.0) {
            stringResource(R.string.tools_assumed_no_altitude)
        } else {
            stringResource(
                R.string.tools_assumed_altitude,
                Formats.depth(context, altitude.value, locale, imperial),
                source(altitude.source),
            )
        },
    )
    LeadNote(
        stringResource(
            R.string.tools_assumed_rule,
            planRuleName(answer.used.gasRule.value.kind),
            source(answer.used.gasRule.source),
        ),
    )
    LeadNote(
        stringResource(
            R.string.tools_plan_assumed_rates,
            Formats.decimal(locale, depthIn(answer.used.descentRateMPerMin.value, imperial), 0),
            rateUnit(imperial),
            source(answer.used.descentRateMPerMin.source),
            Formats.decimal(locale, depthIn(answer.used.ascentRateMPerMin.value, imperial), 0),
            rateUnit(imperial),
            source(answer.used.ascentRateMPerMin.source),
        ),
    )
    LeadNote(stringResource(R.string.tools_plan_assumed_model))
}

@Composable
private fun PlanDiverResult(
    index: Int,
    diver: ApiToolsGasPlanPost200ResponseDiversItem,
    turn: Boolean,
    imperial: Boolean,
    locale: Locale,
) {
    val context = LocalContext.current
    val fallbackName = stringResource(R.string.tools_plan_diver_n, index + 1)
    val name = diver.name.ifBlank { fallbackName }
    val negative = diver.marginBar < 0.0
    val marginText = if (diver.marginBar < 0.0) {
        "−" + Formats.pressure(context, -diver.marginBar, locale, imperial)
    } else {
        Formats.pressure(context, diver.marginBar, locale, imperial)
    }
    Tile {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, modifier = Modifier.weight(1f), style = DiveHubText.label)
            if (diver.controlling) Badge(stringResource(R.string.tools_plan_controls))
        }
        FactRow(
            label = stringResource(R.string.tools_plan_col_gas),
            value = stringResource(R.string.tools_plan_litres, Math.round(diver.litres).toString()),
        )
        FactRow(
            label = stringResource(R.string.tools_plan_col_end),
            value = Formats.pressure(context, diver.endPressureBar, locale, imperial),
            showTopDivider = true,
        )
        FactRow(
            label = stringResource(R.string.tools_plan_col_rock_bottom),
            value = Formats.pressure(context, diver.rockBottom.maxOfOrNull { it.pressureBar } ?: 0.0, locale, imperial),
            showTopDivider = true,
        )
        if (turn) {
            FactRow(
                label = stringResource(R.string.tools_plan_col_turn),
                value = diver.turnPressureBar?.let { Formats.pressure(context, it, locale, imperial) } ?: "–",
                showTopDivider = true,
            )
        }
        FactRow(
            label = stringResource(R.string.tools_plan_col_ascend),
            value = Formats.pressure(context, diver.ascentPressureBar, locale, imperial),
            showTopDivider = true,
        )
        FactRow(
            label = stringResource(R.string.tools_plan_col_margin),
            value = marginText,
            showTopDivider = true,
            valueIcon = if (negative) R.drawable.ic_octagon_alert else null,
            valueColor = if (negative) DiveHubColors.danger else Color.Unspecified,
        )
        if (diver.belowRockBottom) {
            LeadNote(stringResource(R.string.tools_plan_below_rock_bottom_diver))
        }
    }
}

@Composable
private fun GoodLine(text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { setLiveRegion(NoticeLevel.Good) },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalAlignment = Alignment.Top,
    ) {
        DiveHubIcon(
            icon = R.drawable.ic_circle_check,
            contentDescription = null,
            tint = DiveHubColors.good,
            modifier = Modifier.size(noticeIconSize()),
        )
        Text(text, style = DiveHubText.bodyStrong, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
internal fun LeadNote(text: String, color: Color = Color.Unspecified) {
    Text(
        text,
        style = LeadStyle,
        color = if (color == Color.Unspecified) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            color
        },
    )
}

@Composable
internal fun ChoiceGroup(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        Text(label, style = FieldLabelStyle)
        content()
    }
}

@Composable
internal fun InsetBlock(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(Radius.box)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, DiveHubColors.border, shape)
            .padding(Spacing.s3),
        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        content = content,
    )
}

@Composable
private fun TwoUp(first: @Composable () -> Unit, second: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columnWidth = GridMinColumn * LocalDensity.current.fontScale
        if (maxWidth >= columnWidth * 2 + Spacing.s3) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
            ) {
                Box(Modifier.weight(1f)) { first() }
                Box(Modifier.weight(1f)) { second() }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
                first()
                second()
            }
        }
    }
}

@Composable
internal fun toolErrorMessage(code: String?): String = stringResource(
    when (code) {
        ToolsError.INVALID_INPUT -> R.string.tools_error_invalid_input
        ToolsError.GAS_NOT_BREATHABLE -> R.string.tools_error_gas_not_breathable
        ToolsError.SUIT_INVALID -> R.string.tools_error_suit_invalid
        else -> R.string.tools_error_unknown
    },
)

@Composable
internal fun waterInSentence(name: String?): String = stringResource(
    when (name) {
        "fresh" -> R.string.water_in_sentence_fresh
        "brackish" -> R.string.water_in_sentence_brackish
        "en13319" -> R.string.water_in_sentence_en13319
        "custom" -> R.string.water_in_sentence_custom
        else -> R.string.water_in_sentence_salt
    },
)

@Composable
private fun planWaterName(water: PlanningWater): String = stringResource(
    when (water) {
        PlanningWater.fresh -> R.string.water_fresh
        PlanningWater.en13319 -> R.string.water_en13319
        else -> R.string.water_salt
    },
)

@Composable
internal fun planRuleName(rule: String): String = stringResource(
    when (rule) {
        RULE_RESERVE -> R.string.tools_rule_reserve
        RULE_ASCENT_PRESSURE -> R.string.tools_rule_ascent_pressure
        RULE_HALVES -> R.string.tools_plan_rule_halves
        RULE_THIRDS -> R.string.tools_plan_rule_thirds
        RULE_SIXTHS -> R.string.tools_plan_rule_sixths
        else -> R.string.tools_rule_rock_bottom
    },
)

private fun segmentName(kind: String): Int = when (kind) {
    "descent" -> R.string.tools_plan_segment_descent
    "ascent" -> R.string.tools_plan_segment_ascent
    "safety_stop" -> R.string.tools_plan_segment_safety_stop
    else -> R.string.tools_plan_segment_descent
}

@Composable
internal fun rateUnit(imperial: Boolean): String = stringResource(
    if (imperial) R.string.tools_plan_unit_rate_imperial else R.string.tools_plan_unit_rate_metric,
)

private fun defaultRateHint(metresPerMinute: Double, imperial: Boolean): String =
    Math.round(depthIn(metresPerMinute, imperial)).toString()

private val PickerRowHeight = 56.dp
private val PickerChipHeight = 48.dp
private val PickerFadeWidth = 32.dp
private val PickerSkeletonChipWidths = listOf(88.dp, 112.dp, 96.dp)

/** Three chip-shaped blocks of the kit chip's height; widths follow the font scale like the chips' labels do. */
@Composable
private fun PickerSkeletonRow() {
    val fontScale = LocalDensity.current.fontScale
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = PickerRowHeight).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PickerSkeletonChipWidths.forEach { width ->
            SkeletonBar(Modifier.width(width * fontScale), height = PickerChipHeight, shape = CircleShape)
        }
    }
}

/** The loaded slot: one row of chips that scrolls sideways, or one quiet line when there are none or the read failed. */
@Composable
private fun PickerRow(state: GasPlanUiState, inputs: GasPlanInputs, onAddDiver: (ToolDiverSource) -> Unit) {
    val quiet = when {
        state.storeError != null -> R.string.tools_plan_pick_error
        state.knownDivers.isEmpty() -> R.string.tools_plan_pick_none
        else -> null
    }
    if (quiet != null) {
        Box(Modifier.fillMaxWidth().heightIn(min = PickerRowHeight).padding(top = 4.dp), contentAlignment = Alignment.TopStart) {
            Text(
                stringResource(quiet),
                style = LeadStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }
    val scroll = rememberScrollState()
    val fade = scroll.canScrollForward
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PickerRowHeight)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                if (fade) {
                    val width = PickerFadeWidth.toPx()
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Black, Color.Transparent),
                            startX = size.width - width,
                            endX = size.width,
                        ),
                        topLeft = Offset(size.width - width, 0f),
                        size = Size(width, size.height),
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
            .horizontalScroll(scroll)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        state.knownDivers.forEach { diver ->
            val added = inputs.divers.any { it.diverId == diver.id }
            FilterChip(
                label = if (diver.planningSac?.source == PlanningSacSource.logbook) {
                    stringResource(R.string.tools_plan_pick_with_logbook, diver.name)
                } else {
                    diver.name
                },
                selected = added,
                enabled = !added,
                onClick = { onAddDiver(diver) },
            )
        }
    }
}
