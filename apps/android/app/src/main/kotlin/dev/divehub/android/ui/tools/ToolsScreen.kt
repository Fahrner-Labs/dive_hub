package dev.divehub.android.ui.tools

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTopBar
import dev.divehub.android.ui.Formats
import dev.divehub.android.ui.LargeTextFontScale
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.Badge
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.FactRow
import dev.divehub.android.ui.components.FilterChip
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.NumberField as KitNumberField
import dev.divehub.android.ui.components.SettingsRow
import dev.divehub.android.ui.components.Skeleton
import dev.divehub.android.ui.components.SkeletonFactRow
import dev.divehub.android.ui.components.SkeletonTextBlock
import dev.divehub.android.ui.components.SkeletonTextLine
import dev.divehub.android.ui.components.Tile
import dev.divehub.android.ui.components.TileSurface
import dev.divehub.android.ui.dive.DiveDetailText
import dev.divehub.android.ui.formatSyncTime
import dev.divehub.api.models.ApiToolsBottomTimeGet200Response
import dev.divehub.api.models.ApiToolsGasGet200Response
import dev.divehub.shared.planning.PlanningWater
import dev.divehub.shared.tools.RULE_ASCENT_PRESSURE
import dev.divehub.shared.tools.RULE_RESERVE
import dev.divehub.shared.tools.RULE_ROCK_BOTTOM
import dev.divehub.shared.tools.ToolsError
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Which tool the Tools route shows; [Index] is the tab root and every tool is pushed above it. */
enum class ToolPage { Index, Gas, Plan, Lead, Loadings }

/** The tools route: opens the synced store once so a Diver's values are there before the first keystroke. */
@Composable
fun ToolsRoute(
    viewModel: ToolsViewModel,
    planViewModel: GasPlanViewModel,
    leadViewModel: LeadEstimateViewModel,
    loadingsViewModel: LoadingsViewModel,
    units: String?,
    page: ToolPage,
    onPage: (ToolPage) -> Unit,
    onOpenDive: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val imperial = Formats.imperial(units, locale)
    LaunchedEffect(Unit) { viewModel.start(imperial) }
    LaunchedEffect(imperial) { viewModel.setUnits(imperial) }
    when (page) {
        ToolPage.Index -> ToolsIndexScreen(onOpen = onPage)
        ToolPage.Plan -> GasPlanRoute(
            viewModel = planViewModel,
            units = units,
            onBack = { onPage(ToolPage.Index) },
        )
        ToolPage.Lead -> LeadEstimateRoute(
            viewModel = leadViewModel,
            units = units,
            onBack = { onPage(ToolPage.Index) },
            onOpenDive = onOpenDive,
        )
        ToolPage.Loadings -> LoadingsRoute(
            viewModel = loadingsViewModel,
            onBack = { onPage(ToolPage.Index) },
        )
        ToolPage.Gas -> ToolsScreen(
            state = state,
            imperial = imperial,
            onBack = { onPage(ToolPage.Index) },
            onChange = viewModel::update,
            onReload = viewModel::reload,
        )
    }
}

private val PlanGutter = 14.dp
private val PlanBottom = 20.dp
private val PlanTileInset = 4.dp
private val PlanRowMinHeight = 64.dp

/**
 * The Plan tab root (A-15, S3b): one tile of the four tool rows from the kit, under the top bar with the account
 * avatar. Each row pushes its tool full-screen; the bottom bar stays on Plan and back returns here.
 */
@Composable
fun ToolsIndexScreen(onOpen: (ToolPage) -> Unit) {
    Scaffold(
        topBar = { DiveHubTopBar(title = stringResource(R.string.tools_title)) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = PlanGutter, end = PlanGutter, bottom = PlanBottom),
        ) {
            TileSurface(
                contentPadding = PaddingValues(horizontal = Spacing.s4, vertical = PlanTileInset),
                verticalArrangement = Arrangement.Top,
            ) {
                ToolLink(
                    icon = R.drawable.ic_gauge,
                    title = stringResource(R.string.tools_gas_numbers),
                    summary = stringResource(R.string.tools_gas_numbers_summary),
                    onClick = { onOpen(ToolPage.Gas) },
                )
                ToolLink(
                    icon = R.drawable.ic_clipboard_list,
                    title = stringResource(R.string.tools_plan_title),
                    summary = stringResource(R.string.tools_plan_summary),
                    onClick = { onOpen(ToolPage.Plan) },
                    showTopDivider = true,
                )
                ToolLink(
                    icon = R.drawable.ic_weight,
                    title = stringResource(R.string.tools_lead_title),
                    summary = stringResource(R.string.tools_lead_summary),
                    onClick = { onOpen(ToolPage.Lead) },
                    showTopDivider = true,
                )
                ToolLink(
                    icon = R.drawable.ic_activity,
                    title = stringResource(R.string.tools_loadings_title),
                    summary = stringResource(R.string.tools_loadings_summary),
                    onClick = { onOpen(ToolPage.Loadings) },
                    showTopDivider = true,
                )
            }
        }
    }
}

@Composable
private fun ToolLink(
    @DrawableRes icon: Int,
    title: String,
    summary: String,
    onClick: () -> Unit,
    showTopDivider: Boolean = false,
) {
    SettingsRow(
        title = title,
        subtitle = summary,
        icon = icon,
        onClick = onClick,
        showChevron = true,
        showTopDivider = showTopDivider,
        modifier = Modifier.heightIn(min = PlanRowMinHeight),
    )
}

@Composable
internal fun Card(content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), content = { content() })
    }
}

@Composable
internal fun NumberField(
    value: String,
    label: String,
    unit: String,
    modifier: Modifier,
    onChange: (String) -> Unit,
    labelAboveAtLargeText: Boolean = false,
) {
    val text = if (unit.isBlank()) label else "$label ($unit)"
    if (labelAboveAtLargeText && LocalDensity.current.fontScale >= LargeTextFontScale) {
        Column(modifier) {
            Text(
                text,
                style = DiveHubText.label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.s1))
            OutlinedTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        }
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = modifier,
            label = { Text(text) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
    }
}

@Composable
internal fun Fact(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

private val ToolsGutter = 14.dp
private val ToolsTopInset = 4.dp
private val ToolsBottomInset = 24.dp
private val FieldGridMinWidth = 130.dp
private val FieldGridGap = 12.dp
private val FieldGridRowGap = 14.dp
private val FactGroupGap = 10.dp
private val NoteGap = 6.dp
private val AnswerUnitGap = 6.dp
private val AnswerLabelGap = 2.dp
private val TargetMinHeight = 48.dp
private val CheckboxSize = 22.dp
private val CheckboxCorner = 6.dp
private val CheckboxBorder = 2.dp
private val CheckboxCheck = 16.dp
private val CheckboxCheckStroke = 3.dp
private const val SkeletonValueFraction = 0.25f
private val SkeletonValueBar = 18.dp

/** The answer card of [ToolsScreen]; its skeleton and its loaded form share this tag so a test compares their bounds. */
internal const val GasAnswerTag = "tools-gas-answer"

/** The Settings card of [ToolsScreen]; a test checks it keeps its place across the answer's states (FAH-997). */
internal const val GasSettingsTag = "tools-gas-settings"

private val SettingsLabelStyle: TextStyle = DiveHubText.label.copy(fontSize = 13.sp, lineHeight = 17.sp)
private val AnswerValueStyle: TextStyle = DiveHubText.hero.copy(fontSize = 30.sp, lineHeight = 33.sp, letterSpacing = 0.sp)
private val AnswerUnitStyle: TextStyle = DiveHubText.body.copy(fontSize = 16.sp, lineHeight = 20.sp)
private val CheckboxTextStyle: TextStyle = DiveHubText.body.copy(fontSize = 14.sp, lineHeight = 19.sp)

/**
 * Gas numbers and a bottom time (A-16, F5), fully offline (FAH-274; ADR 0032). The notice is above the inputs and
 * every answer says it again; every answer names what it assumed and which limit binds. The screen draws only
 * [state], so its contract-visible states have screenshot tests.
 */
@Composable
fun ToolsScreen(
    state: ToolsUiState,
    imperial: Boolean,
    onBack: () -> Unit,
    onChange: ((ToolsInputs) -> ToolsInputs) -> Unit,
    onReload: () -> Unit,
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val o2ErrorText = stringResource(R.string.tools_error_gas_not_breathable)
    val o2Error = o2ErrorText.takeIf { state.gasError == ToolsError.GAS_NOT_BREATHABLE }
    Scaffold(
        topBar = { DiveHubTopBar(title = stringResource(R.string.tools_gas_numbers), onBack = onBack) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = ToolsGutter, end = ToolsGutter, top = ToolsTopInset, bottom = ToolsBottomInset),
            verticalArrangement = Arrangement.spacedBy(ToolsSectionGap),
        ) {
            Notice(stringResource(R.string.tools_notice), NoticeLevel.Info)
            DiveTile(state.inputs, imperial, o2Error, o2ErrorText, onChange)
            CylinderTile(state.inputs, imperial, onChange)
            GasSettingsTile(state.inputs, imperial, onChange)
            if (!state.loading && state.storeError != null) {
                StoreErrorBlock(onRetry = onReload)
            } else {
                Tile(Modifier.testTag(GasAnswerTag)) {
                    TileHeading(stringResource(R.string.tools_answer))
                    Skeleton(
                        loading = state.loading,
                        skeleton = { GasAnswerSkeleton(state.inputs, imperial, locale) },
                        content = { GasAnswerContent(state, imperial, locale) },
                    )
                }
            }
            val hasAnswer = !state.loading && state.storeError == null &&
                state.gasError != ToolsError.GAS_NOT_BREATHABLE &&
                (state.gas != null || state.bottom != null)
            if (state.bottom != null && hasAnswer) {
                AssumptionsTile(state.bottom, imperial, locale)
                LeadText(stringResource(R.string.tools_flying))
            }
            if (state.personalized && hasAnswer) {
                StalenessLabel(state.syncedAt, profilesComplete = true)
            }
        }
    }
}

@Composable
private fun FieldGrid(
    modifier: Modifier = Modifier,
    fields: List<@Composable (Modifier) -> Unit>,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val minField = FieldGridMinWidth * LocalDensity.current.fontScale
        val columns = if (maxWidth >= minField * 2 + FieldGridGap) 2 else 1
        Column(verticalArrangement = Arrangement.spacedBy(FieldGridRowGap)) {
            fields.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FieldGridGap)) {
                    row.forEach { field ->
                        Box(Modifier.weight(1f)) { field(Modifier.fillMaxWidth()) }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun DiveTile(
    inputs: ToolsInputs,
    imperial: Boolean,
    o2Error: String?,
    o2ErrorText: String,
    onChange: ((ToolsInputs) -> ToolsInputs) -> Unit,
) {
    Tile {
        TileHeading(stringResource(R.string.tools_inputs_title))
        FieldGrid(
            fields = listOf(
                { modifier ->
                    KitNumberField(
                        value = inputs.o2,
                        onValueChange = { value -> onChange { it.copy(o2 = value) } },
                        label = stringResource(R.string.tools_oxygen),
                        unit = stringResource(R.string.tools_unit_percent),
                        modifier = modifier,
                        error = o2Error,
                        reserveMessage = o2ErrorText,
                    )
                },
                { modifier ->
                    KitNumberField(
                        value = inputs.helium,
                        onValueChange = { value -> onChange { it.copy(helium = value) } },
                        label = stringResource(R.string.tools_helium),
                        unit = stringResource(R.string.tools_unit_percent),
                        modifier = modifier,
                    )
                },
            ),
        )
        KitNumberField(
            value = inputs.depth,
            onValueChange = { value -> onChange { it.copy(depth = value) } },
            label = stringResource(R.string.tools_depth),
            unit = depthUnit(imperial),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CylinderTile(
    inputs: ToolsInputs,
    imperial: Boolean,
    onChange: ((ToolsInputs) -> ToolsInputs) -> Unit,
) {
    Tile {
        TileHeading(stringResource(R.string.tools_cylinder_title))
        FieldGrid(
            fields = listOf(
                { modifier ->
                    KitNumberField(
                        value = inputs.volume,
                        onValueChange = { value -> onChange { it.copy(volume = value) } },
                        label = stringResource(R.string.tools_volume),
                        unit = stringResource(R.string.tools_unit_litres),
                        modifier = modifier,
                    )
                },
                { modifier ->
                    KitNumberField(
                        value = inputs.pressure,
                        onValueChange = { value -> onChange { it.copy(pressure = value) } },
                        label = stringResource(R.string.tools_start_pressure),
                        unit = pressureUnit(imperial),
                        modifier = modifier,
                    )
                },
            ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GasSettingsTile(
    inputs: ToolsInputs,
    imperial: Boolean,
    onChange: ((ToolsInputs) -> ToolsInputs) -> Unit,
) {
    val selectedRule = inputs.rule ?: RULE_ROCK_BOTTOM
    Tile(Modifier.testTag(GasSettingsTag)) {
        TileHeading(stringResource(R.string.tools_settings_title))
        Column(verticalArrangement = Arrangement.spacedBy(FactGroupGap)) {
            Text(
                stringResource(R.string.tools_water),
                style = SettingsLabelStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ChoiceChips(
                options = listOf(
                    "fresh" to stringResource(R.string.water_fresh),
                    "salt" to stringResource(R.string.water_salt),
                    "en13319" to stringResource(R.string.water_en13319),
                ),
                selectedKey = inputs.water.name,
                onSelect = { key -> onChange { it.copy(water = PlanningWater.valueOf(key)) } },
            )
        }
        KitNumberField(
            value = inputs.altitude,
            onValueChange = { value -> onChange { it.copy(altitude = value) } },
            label = stringResource(R.string.tools_altitude),
            unit = depthUnit(imperial),
            modifier = Modifier.fillMaxWidth(),
        )
        Column(verticalArrangement = Arrangement.spacedBy(FactGroupGap)) {
            Text(
                stringResource(R.string.tools_gas_rule),
                style = SettingsLabelStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ChoiceChips(
                options = listOf(
                    RULE_ROCK_BOTTOM to ruleName(RULE_ROCK_BOTTOM),
                    RULE_RESERVE to ruleName(RULE_RESERVE),
                    RULE_ASCENT_PRESSURE to ruleName(RULE_ASCENT_PRESSURE),
                ),
                selectedKey = selectedRule,
                onSelect = { rule ->
                    // Rock bottom is the route's default: leaving it unset keeps its source `default`, not `request`.
                    onChange { it.copy(rule = rule.takeUnless { name -> name == RULE_ROCK_BOTTOM }, bar = "") }
                },
            )
            LeadText(
                stringResource(
                    when (selectedRule) {
                        RULE_RESERVE -> R.string.tools_rule_reserve_explanation
                        RULE_ASCENT_PRESSURE -> R.string.tools_rule_ascent_explanation
                        else -> R.string.tools_rule_rock_bottom_explanation
                    },
                ),
            )
        }
        if (inputs.rule == RULE_RESERVE || inputs.rule == RULE_ASCENT_PRESSURE) {
            KitNumberField(
                value = inputs.bar,
                onValueChange = { value -> onChange { it.copy(bar = value) } },
                label = stringResource(
                    if (inputs.rule == RULE_RESERVE) {
                        R.string.tools_rule_bar_reserve
                    } else {
                        R.string.tools_rule_bar_ascent
                    },
                ),
                unit = pressureUnit(imperial),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        FieldGrid(
            fields = listOf(
                { modifier ->
                    KitNumberField(
                        value = inputs.sac,
                        onValueChange = { value -> onChange { it.copy(sac = value) } },
                        label = stringResource(R.string.tools_sac),
                        unit = stringResource(R.string.tools_unit_sac),
                        modifier = modifier,
                    )
                },
                { modifier ->
                    KitNumberField(
                        value = inputs.gf,
                        onValueChange = { value -> onChange { it.copy(gf = value) } },
                        label = stringResource(R.string.tools_gf_high),
                        unit = stringResource(R.string.tools_unit_percent),
                        modifier = modifier,
                    )
                },
                { modifier ->
                    KitNumberField(
                        value = inputs.ppo2Working,
                        onValueChange = { value -> onChange { it.copy(ppo2Working = value) } },
                        label = stringResource(R.string.tools_ppo2_working),
                        unit = stringResource(R.string.tools_unit_pressure_metric),
                        modifier = modifier,
                    )
                },
                { modifier ->
                    KitNumberField(
                        value = inputs.ppo2Contingency,
                        onValueChange = { value -> onChange { it.copy(ppo2Contingency = value) } },
                        label = stringResource(R.string.tools_ppo2_contingency),
                        unit = stringResource(R.string.tools_unit_pressure_metric),
                        modifier = modifier,
                    )
                },
            ),
        )
        CheckboxRow(
            text = stringResource(R.string.tools_oxygen_narcotic),
            checked = inputs.oxygenNarcotic,
            onCheckedChange = { value -> onChange { it.copy(oxygenNarcotic = value) } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceChips(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        options.forEach { (key, label) ->
            FilterChip(
                label = label,
                selected = key == selectedKey,
                onClick = { onSelect(key) },
            )
        }
    }
}

@Composable
private fun CheckboxRow(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val borderStrong = MaterialTheme.colorScheme.outline
    val shape = RoundedCornerShape(CheckboxCorner)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = TargetMinHeight)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
    ) {
        Box(
            Modifier
                .size(CheckboxSize)
                .then(
                    if (checked) {
                        Modifier.background(accent, shape)
                    } else {
                        Modifier.border(CheckboxBorder, borderStrong, shape)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Canvas(Modifier.size(CheckboxCheck)) {
                    val path = Path().apply {
                        moveTo(size.width * 0.12f, size.height * 0.52f)
                        lineTo(size.width * 0.40f, size.height * 0.80f)
                        lineTo(size.width * 0.88f, size.height * 0.22f)
                    }
                    drawPath(
                        path = path,
                        color = onAccent,
                        style = Stroke(
                            width = CheckboxCheckStroke.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }
        }
        Text(text, style = CheckboxTextStyle)
    }
}

/**
 * The skeleton of the default plan's answer (FAH-995): bottom time, the three limits, the mix and the two notes, built
 * from the real [FactRow]s, headings and static sentences with a bar in each value slot, so the answer card is as tall
 * as the loaded one and nothing below it jumps. An answer with another shape (no depth, a notice) has another height.
 */
@Composable
private fun GasAnswerSkeleton(inputs: ToolsInputs, imperial: Boolean, locale: Locale) {
    val context = LocalContext.current
    val depthM = inputs.depth.trim().toDoubleOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            Column(verticalArrangement = Arrangement.spacedBy(AnswerLabelGap)) {
                Text(
                    stringResource(R.string.tools_bottom_time),
                    style = SettingsLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SkeletonTextLine(AnswerValueStyle, SkeletonValueFraction, barHeight = SkeletonValueBar)
                SkeletonTextBlock(
                    LeadStyle,
                    stringResource(R.string.tools_bottom_limited_by, limitWord("gas", context)),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(FactGroupGap)) {
                Text(stringResource(R.string.tools_limits_title), style = SubHeadingStyle)
                listOf(
                    R.string.tools_limit_name_ndl,
                    R.string.tools_limit_name_oxygen,
                    R.string.tools_limit_name_gas,
                ).forEachIndexed { index, label ->
                    SkeletonFactRow(stringResource(label), showTopDivider = index > 0)
                }
            }
            SkeletonTextBlock(
                LeadStyle,
                stringResource(R.string.tools_bottom_ascent_rock_bottom, Formats.pressure(context, 108.0, locale, imperial)) +
                    " " + stringResource(R.string.tools_bottom_otu, 16) + ".",
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(FactGroupGap)) {
            Text(stringResource(R.string.tools_gas_mix_title), style = SubHeadingStyle)
            val depth = depthM?.let { Formats.depth(context, it, locale, imperial) }
            listOfNotNull(
                stringResource(R.string.tools_gas_mod_working, "1.4"),
                stringResource(R.string.tools_gas_mod_contingency, "1.6"),
                depth?.let { stringResource(R.string.tools_gas_ppo2, it) },
                depth?.let { stringResource(R.string.tools_gas_best_mix, it) },
                depth?.let { stringResource(R.string.tools_gas_ead) },
                depth?.let { stringResource(R.string.tools_gas_end) },
            ).forEachIndexed { index, label -> SkeletonFactRow(label, showTopDivider = index > 0) }
            LeadText(stringResource(R.string.tools_gas_rounded))
        }
        LeadText(stringResource(R.string.tools_estimate_short))
    }
}

@Composable
private fun GasAnswerContent(state: ToolsUiState, imperial: Boolean, locale: Locale) {
    val context = LocalContext.current
    val gas = state.gas
    val bottom = state.bottom
    val notBreathable = state.gasError == ToolsError.GAS_NOT_BREATHABLE
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        if (state.storeEmpty) {
            Notice(
                text = stringResource(R.string.tools_empty_store),
                level = NoticeLevel.Info,
                title = stringResource(R.string.tools_no_store_title),
            )
        }
        if (notBreathable) {
            LeadText(stringResource(R.string.tools_gas_empty))
            LeadText(stringResource(R.string.tools_bottom_empty))
            return@Column
        }
        state.bottomError?.let { ErrorText(it) }
        state.gasError?.let { ErrorText(it) }
        if (gas == null && bottom == null && state.gasError == null && state.bottomError == null) {
            LeadText(stringResource(R.string.tools_gas_empty))
            LeadText(stringResource(R.string.tools_bottom_empty))
            return@Column
        }
        val hypoxic = gas?.hypoxic == true
        if (hypoxic) {
            Notice(
                text = stringResource(R.string.tools_gas_hypoxic_body),
                level = NoticeLevel.Danger,
                title = stringResource(R.string.tools_gas_hypoxic),
                loud = true,
                announce = true,
            )
        }
        val outside = bottom?.status == "outside_limits"
        if (bottom != null && outside && !hypoxic) {
            Notice(
                text = outsideReason(bottom, context, locale, imperial),
                level = NoticeLevel.Danger,
                title = stringResource(R.string.tools_bottom_outside),
                loud = true,
                announce = true,
            )
            if (bottom.reason != "mod") {
                bottom.modM?.let { modM ->
                    LeadText(
                        stringResource(
                            R.string.tools_bottom_mod,
                            Formats.depth(context, modM, locale, imperial),
                        ),
                    )
                }
            }
        }
        if (bottom != null && !outside && !hypoxic) {
            if (bottom.ppO2AboveWorking == true) {
                Notice(
                    text = stringResource(R.string.tools_bottom_above_body),
                    level = NoticeLevel.Warning,
                    title = stringResource(
                        R.string.tools_bottom_above_working,
                        Formats.decimal(locale, bottom.ppO2AtDepth ?: 0.0, 2),
                    ),
                    announce = true,
                )
            }
            bottom.recentDiveEndedAt?.let { ended ->
                val datePattern = stringResource(R.string.tools_date_pattern)
                Notice(
                    text = stringResource(R.string.tools_bottom_recent_body),
                    level = NoticeLevel.Warning,
                    title = stringResource(R.string.tools_bottom_recent_title, dateTime(ended, locale, datePattern)),
                    announce = true,
                )
            }
            BottomTimeBody(bottom, imperial, locale)
        }
        if (gas != null) {
            GasBody(gas, imperial, locale)
        }
        if (gas != null || bottom != null) {
            LeadText(stringResource(R.string.tools_estimate_short))
        }
    }
}

@Composable
private fun outsideReason(
    answer: ApiToolsBottomTimeGet200Response,
    context: Context,
    locale: Locale,
    imperial: Boolean,
): String = when (answer.reason) {
    "mod" -> stringResource(
        R.string.tools_bottom_reason_mod,
        answer.modM?.let { Formats.depth(context, it, locale, imperial) } ?: "–",
    )
    "gas" -> stringResource(R.string.tools_bottom_reason_gas)
    else -> stringResource(R.string.tools_bottom_reason_depth)
}

@Composable
private fun BottomTimeBody(
    answer: ApiToolsBottomTimeGet200Response,
    imperial: Boolean,
    locale: Locale,
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        Column(verticalArrangement = Arrangement.spacedBy(AnswerLabelGap)) {
            Text(
                stringResource(R.string.tools_bottom_time),
                style = SettingsLabelStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row {
                Text(
                    (answer.minutes ?: 0).toString(),
                    modifier = Modifier.alignByBaseline(),
                    style = AnswerValueStyle,
                )
                Spacer(Modifier.width(AnswerUnitGap))
                Text(
                    stringResource(R.string.tools_plan_unit_minutes),
                    modifier = Modifier.alignByBaseline(),
                    style = AnswerUnitStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val binding = answer.binding.orEmpty().filter { it.isNotBlank() }
            if (binding.isNotEmpty()) {
                LeadText(
                    stringResource(
                        R.string.tools_bottom_limited_by,
                        binding.map { limitWord(it, context) }.reduce { left, right ->
                            "$left ${context.getString(R.string.tools_bottom_and)} $right"
                        },
                    ),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(FactGroupGap)) {
            Text(stringResource(R.string.tools_limits_title), style = SubHeadingStyle)
            val binding = answer.binding.orEmpty()
            val noLimit = stringResource(R.string.tools_limit_none)
            val noCylinder = stringResource(R.string.tools_limit_no_cylinder)
            LimitFactRow(
                label = stringResource(R.string.tools_limit_name_ndl),
                value = limitValue(answer.limits?.ndl, noLimit),
                now = "ndl" in binding,
            )
            LimitFactRow(
                label = stringResource(R.string.tools_limit_name_oxygen),
                value = limitValue(answer.limits?.oxygen, noLimit),
                showTopDivider = true,
                now = "oxygen" in binding,
            )
            LimitFactRow(
                label = stringResource(R.string.tools_limit_name_gas),
                value = limitValue(answer.limits?.gas, noCylinder),
                showTopDivider = true,
                now = "gas" in binding,
            )
        }
        val notes = buildList {
            answer.ascentPressureBar?.let {
                add(
                    stringResource(
                        if (answer.used.gasRule.value.kind == RULE_ROCK_BOTTOM) {
                            R.string.tools_bottom_ascent_rock_bottom
                        } else {
                            R.string.tools_bottom_ascent
                        },
                        Formats.pressure(context, it, locale, imperial),
                    ),
                )
            }
            answer.otu?.let { add(stringResource(R.string.tools_bottom_otu, Math.round(it).toInt()) + ".") }
        }
        if (notes.isNotEmpty()) LeadText(notes.joinToString(" "))
    }
}

@Composable
private fun LimitFactRow(label: String, value: String, showTopDivider: Boolean = false, now: Boolean = false) {
    val badgeLabel = if (now) stringResource(R.string.tools_limit_binding) else null
    FactRow(
        label = label,
        value = value,
        showTopDivider = showTopDivider,
        valueLeading = badgeLabel?.let { text ->
            { Badge(text = text, icon = R.drawable.ic_check) }
        },
    )
}

@Composable
private fun limitValue(value: Double?, fallback: String): String =
    value?.let { stringResource(R.string.tools_bottom_minutes, it.toInt()) } ?: fallback

@Composable
private fun GasBody(answer: ApiToolsGasGet200Response, imperial: Boolean, locale: Locale) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(FactGroupGap)) {
        Text(stringResource(R.string.tools_gas_mix_title), style = SubHeadingStyle)
        val facts = buildList {
            add(
                stringResource(R.string.tools_gas_mod_working, ppO2Value(locale, answer.ppO2Limits.working)) to
                    Formats.depth(context, answer.modWorkingM, locale, imperial),
            )
            add(
                stringResource(R.string.tools_gas_mod_contingency, ppO2Value(locale, answer.ppO2Limits.contingency)) to
                    Formats.depth(context, answer.modContingencyM, locale, imperial),
            )
            answer.atDepth?.let { atDepth ->
                add(
                    stringResource(R.string.tools_gas_ppo2, Formats.depth(context, atDepth.depthM, locale, imperial)) to
                        stringResource(R.string.tools_pressure_bar, Formats.decimal(locale, atDepth.ppO2, 2)),
                )
                add(
                    stringResource(R.string.tools_gas_best_mix, Formats.depth(context, atDepth.depthM, locale, imperial)) to
                        stringResource(R.string.tools_percent_value, atDepth.bestMixPercent.toString()),
                )
                add(
                    stringResource(R.string.tools_gas_ead) to
                        Formats.depth(context, atDepth.eadM, locale, imperial),
                )
                add(
                    stringResource(R.string.tools_gas_end) to
                        Formats.depth(context, atDepth.endM, locale, imperial),
                )
            }
        }
        facts.forEachIndexed { index, (label, value) ->
            FactRow(label = label, value = value, showTopDivider = index > 0)
        }
        LeadText(stringResource(R.string.tools_gas_rounded))
    }
}

private fun ppO2Value(locale: Locale, value: Double): String {
    val text = Formats.decimal(locale, value, 2)
    val trimmed = text.trimEnd('0').trimEnd('.', ',')
    return trimmed.ifEmpty { text }
}

@Composable
private fun AssumptionsTile(
    answer: ApiToolsBottomTimeGet200Response,
    imperial: Boolean,
    locale: Locale,
) {
    val context = LocalContext.current
    val used = answer.used
    Tile {
        TileHeading(stringResource(R.string.tools_assumptions))
        Column(verticalArrangement = Arrangement.spacedBy(NoteGap)) {
            LeadText(
                stringResource(
                    R.string.tools_assumed_gf,
                    Formats.decimal(locale, used.gfHigh.value, 0),
                    source(used.gfHigh.source),
                ),
            )
            val sac = used.sacLpm
            LeadText(
                if (sac.basedOn != null) {
                    context.resources.getQuantityString(
                        R.plurals.tools_assumed_sac_based,
                        sac.basedOn!!,
                        Formats.decimal(locale, sac.value, 1),
                        source(sac.source),
                        sac.basedOn!!,
                    )
                } else {
                    context.getString(
                        R.string.tools_assumed_sac,
                        Formats.decimal(locale, sac.value, 1),
                        source(sac.source),
                    )
                },
            )
            LeadText(
                stringResource(
                    R.string.tools_assumed_water,
                    DiveDetailText.waterInSentence(context, used.water.value),
                    source(used.water.source),
                ),
            )
            LeadText(
                if (used.altitudeM.source == "default" && used.altitudeM.value == 0.0) {
                    stringResource(R.string.tools_assumed_no_altitude)
                } else {
                    stringResource(
                        R.string.tools_assumed_altitude,
                        Formats.depth(context, used.altitudeM.value, locale, imperial),
                        source(used.altitudeM.source),
                    )
                },
            )
            LeadText(
                stringResource(
                    R.string.tools_assumed_rule,
                    ruleName(used.gasRule.value.kind),
                    source(used.gasRule.source),
                ),
            )
            LeadText(stringResource(R.string.tools_assumed_model))
        }
    }
}

@Composable
internal fun ErrorText(code: String) {
    Text(
        stringResource(
            when (code) {
                ToolsError.INVALID_INPUT -> R.string.tools_error_invalid_input
                ToolsError.GAS_NOT_BREATHABLE -> R.string.tools_error_gas_not_breathable
                ToolsError.SUIT_INVALID -> R.string.tools_error_suit_invalid
                else -> R.string.tools_error_unknown
            },
        ),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
internal fun Heading(text: String) {
    Text(
        text,
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
internal fun HeadingSmall(text: String) {
    Text(
        text,
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
    )
}

@Composable
internal fun Muted(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun depthUnit(imperial: Boolean): String = stringResource(
    if (imperial) R.string.tools_unit_depth_imperial else R.string.tools_unit_depth_metric,
)

@Composable
internal fun pressureUnit(imperial: Boolean): String = stringResource(
    if (imperial) R.string.tools_unit_pressure_imperial else R.string.tools_unit_pressure_metric,
)

@Composable
private fun ruleName(rule: String): String = stringResource(
    when (rule) {
        RULE_RESERVE -> R.string.tools_rule_reserve
        RULE_ASCENT_PRESSURE -> R.string.tools_rule_ascent_pressure
        else -> R.string.tools_rule_rock_bottom
    },
)

private fun limitWord(limit: String, context: Context): String = context.getString(
    when (limit) {
        "ndl" -> R.string.tools_limit_ndl
        "oxygen" -> R.string.tools_limit_oxygen
        else -> R.string.tools_limit_gas
    },
)

@Composable
internal fun source(source: String): String = stringResource(
    when (source) {
        "request" -> R.string.tools_source_request
        "recording" -> R.string.tools_source_recording
        "logbook" -> R.string.tools_source_logbook
        "site" -> R.string.tools_source_site
        else -> R.string.tools_source_default
    },
)

/** "18 Nov 2026" in UTC, for a Dive's own date. */
@Composable
internal fun dayDate(iso: String): String {
    val locale = LocalContext.current.resources.configuration.locales[0] ?: Locale.getDefault()
    val pattern = stringResource(R.string.tools_day_pattern)
    return try {
        Instant.parse(iso).atZone(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern(pattern, locale))
    } catch (_: Exception) {
        iso
    }
}

/**
 * "Based on dives synced as of <date-time>", with "(dive details still syncing)" while the details phase is
 * incomplete and "(profiles still syncing)" while the profiles phase is (client contract, Offline reads; FAH-276,
 * FAH-299). Every personalized result carries it.
 */
@Composable
internal fun StalenessLabel(
    syncedAt: String?,
    profilesComplete: Boolean,
    @StringRes notSynced: Int = R.string.tools_not_synced,
    detailsComplete: Boolean = true,
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val pattern = stringResource(R.string.tools_date_pattern)
    val text = if (syncedAt != null) {
        stringResource(R.string.tools_synced_at, formatSyncTime(syncedAt, locale, pattern))
    } else {
        stringResource(notSynced)
    }
    val markers = buildList {
        if (!detailsComplete) add(stringResource(R.string.tools_details_syncing))
        if (!profilesComplete) add(stringResource(R.string.tools_profiles_syncing))
    }
    Muted(if (markers.isEmpty()) text else "$text ${markers.joinToString(" ")}")
}

/**
 * "18 Nov 2026, 09:45" in UTC, for the dive-time instants these pages show; a sync timestamp reads in the device's
 * zone instead ([formatSyncTime]).
 */
internal fun dateTime(iso: String, locale: Locale, contextPattern: String): String = try {
    val formatter = DateTimeFormatter.ofPattern(contextPattern, locale)
    Instant.parse(iso).atZone(ZoneOffset.UTC).format(formatter)
} catch (_: Exception) {
    iso
}
