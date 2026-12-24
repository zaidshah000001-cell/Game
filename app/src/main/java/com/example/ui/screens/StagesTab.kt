package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.StageGenerator
import com.example.game.StageInfo
import com.example.ui.theme.PrismTheme

@Composable
fun StagesTab(
    highestStage: Int,
    onSelectStage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismTheme.colors
    val stages = StageGenerator.previewStages

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(2) }) {
            Column(modifier = Modifier.padding(bottom = 6.dp)) {
                Text(
                    text = "SECTOR SELECT",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.tab_stages),
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.inkPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pick any formation or challenge a boss encounter directly.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
            }
        }

        items(stages, key = { it.number }) { stage ->
            StageGridCard(
                stage = stage,
                cleared = stage.number < highestStage,
                onClick = { onSelectStage(stage.number) }
            )
        }
    }
}

@Composable
private fun StageGridCard(
    stage: StageInfo,
    cleared: Boolean,
    onClick: () -> Unit
) {
    val colors = PrismTheme.colors
    val accent = if (stage.isBossStage) colors.magenta else stage.accent.fill
    val bg = if (stage.isBossStage) colors.magentaSoft else colors.surfaceCard
    val shape = RoundedCornerShape(24.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (stage.isBossStage) 10.dp else 6.dp,
                shape = shape,
                ambientColor = accent.copy(alpha = 0.14f),
                spotColor = colors.inkPrimary.copy(alpha = 0.08f)
            )
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("stage_card_${stage.number}"),
        shape = shape,
        color = bg,
        border = BorderStroke(
            width = if (stage.isBossStage) 1.5.dp else 1.dp,
            color = if (stage.isBossStage) colors.magenta.copy(alpha = 0.35f) else colors.border
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = if (stage.isBossStage) 1f else 0.14f)
                ) {
                    Text(
                        text = stage.number.toString().padStart(2, '0'),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (stage.isBossStage) Color.White else accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                when {
                    cleared -> Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Cleared",
                        tint = colors.mint,
                        modifier = Modifier.size(20.dp)
                    )
                    stage.isBossStage -> Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Boss stage",
                        tint = colors.magenta,
                        modifier = Modifier.size(20.dp)
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play stage",
                        tint = colors.inkTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (stage.isBossStage) {
                Text(
                    text = "BOSS STAGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.magenta
                )
                Spacer(modifier = Modifier.height(2.dp))
            }

            Text(
                text = stage.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))
            // Minimal geometric brick preview bar
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val count = if (stage.isBossStage) 3 else 4
                repeat(count) { idx ->
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (stage.isBossStage && idx == 1) 28.dp else 14.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (idx % 2 == 0) 0.9f else 0.4f))
                    )
                }
            }
        }
    }
}
