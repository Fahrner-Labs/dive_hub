package dev.divehub.android.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.LocalButtonEndEdge
import dev.divehub.android.ui.components.LocalButtonStartEdge
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel

internal val ToolsSectionGap = 14.dp

internal val TileHeadingStyle: TextStyle = DiveHubText.bodyStrong.copy(fontSize = 15.sp, lineHeight = 20.sp)
internal val SubHeadingStyle: TextStyle = DiveHubText.bodyStrong.copy(fontSize = 14.sp, lineHeight = 18.sp)
internal val LeadStyle: TextStyle = DiveHubText.body.copy(fontSize = 13.sp, lineHeight = 19.sp)

@Composable
internal fun TileHeading(text: String) {
    Text(text, modifier = Modifier.semantics { heading() }, style = TileHeadingStyle)
}

@Composable
internal fun SubHeading(text: String) {
    Text(text, style = SubHeadingStyle)
}

@Composable
internal fun LeadText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = LeadStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun StoreErrorBlock(onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(ToolsSectionGap)) {
        Notice(
            text = stringResource(R.string.tools_store_error_body),
            level = NoticeLevel.Danger,
            title = stringResource(R.string.tools_store_error_title),
            announce = true,
        )
        CompositionLocalProvider(
            LocalButtonStartEdge provides true,
            LocalButtonEndEdge provides true,
        ) {
            Button(
                text = stringResource(R.string.logbook_retry),
                onClick = onRetry,
                variant = ButtonVariant.Secondary,
                icon = R.drawable.ic_refresh_cw,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
