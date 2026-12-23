package dev.divehub.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.Spacing

internal val TileTitleStyle = DiveHubText.bodyStrong.copy(fontSize = 15.sp, lineHeight = 20.sp)

/**
 * The kit's tile (components.md row 5): the `card` tone, [Radius.tile] corners, a 16 dp content inset, 12 dp between
 * children and the soft [DiveHubColors.tileShadow] lift from K1. Tiles are never nested (ADR 0093): a box inside a tile
 * is a notice or a plain row, not another tile. Rows inside a tile draw their own top hairline ([ListRow]).
 *
 * A tile that opens a detail is one target: pass [onClick] for ripple feedback and the button role; without it the
 * tile is a plain surface.
 */
@Composable
fun Tile(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    TileSurface(
        modifier = modifier,
        onClick = onClick,
        content = content,
    )
}

/** The tile surface shared by [Tile], [SettingsTile] and future grouped rows with their own content inset. */
@Composable
internal fun TileSurface(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(Spacing.s4),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(Spacing.s3),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shadow = DiveHubColors.tileShadow
    val shape = RoundedCornerShape(Radius.tile)
    val interactionSource = remember { MutableInteractionSource() }
    val clickable = if (onClick != null) {
        Modifier
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {}
    } else {
        Modifier
    }
    Column(
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = shadow.elevation,
                shape = shape,
                clip = false,
                ambientColor = shadow.ambient,
                spotColor = shadow.spot,
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface, shape)
            .then(clickable)
            .drawWithContent {
                drawContent()
                if (shadow.insetHighlight != Color.Transparent) {
                    val stroke = 1.dp.toPx()
                    val inset = stroke / 2f
                    drawRoundRect(
                        color = shadow.insetHighlight,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(
                            (Radius.tile.toPx() - inset).coerceAtLeast(0f),
                            (Radius.tile.toPx() - inset).coerceAtLeast(0f),
                        ),
                        style = Stroke(width = stroke),
                    )
                }
            }
            .padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

@Preview(showBackground = true)
@Composable
private fun TilePreview() {
    DiveHubTheme {
        Tile {
            Text("Tile", style = DiveHubText.section)
            Text("Radius 20 dp, soft shadow, 16 dp padding.", style = DiveHubText.meta)
        }
    }
}
