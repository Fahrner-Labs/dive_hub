package dev.divehub.android.ui.navigation

import dev.divehub.android.ui.tools.ToolPage
import kotlinx.serialization.Serializable

/**
 * The app shell's destinations (ADR 0079). They are Serializable so Navigation can encode them in the back stack and
 * restore the dive id and the tool page after process death.
 */
@Serializable
internal data object InstanceRoute

@Serializable
internal data object SignInRoute

@Serializable
internal data object MainRoute

/** Home, the signed-in start screen (F3, FAH-778) and a bottom-bar destination (T1). */
@Serializable
internal data object HomeRoute

@Serializable
internal data object LogbookRoute

@Serializable
internal data class DiveRoute(val id: String)

@Serializable
internal data class DiveEditRoute(val id: String)

/** The Plan destination's tools route (A-15; the index is its root, every tool is pushed above it). */
@Serializable
internal data class ToolsRoute(val page: ToolPage = ToolPage.Index)

/** The Places destination (A-20, F8); read-only dive sites and dive centres with the account avatar. */
@Serializable
internal data object PlacesRoute

/** The Gear destination (A-21, F8); read-only, with the account avatar in the top bar. */
@Serializable
internal data object GearRoute

@Serializable
internal data object SettingsRoute

@Serializable
internal data object SettingsDebugRoute

/** The device-vs-hub decision screen (ADR 0084 D3); opened from the pending indicator, above its origin. */
@Serializable
internal data object ConflictsRoute

@Serializable
internal data object ScanRoute
