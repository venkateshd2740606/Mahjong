package com.mahjong.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.mahjong.R
import com.mahjong.domain.model.MahjongGame
import com.mahjong.domain.model.MahjongTile
import com.mahjong.engine.MahjongEngine
import com.mahjong.engine.MahjongPalette

@Composable
fun MahjongBoard(
    game: MahjongGame,
    reducedMotion: Boolean,
    onTileClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val boardDescription = stringResource(R.string.mahjong_solitaire)
    val activeTiles = game.tiles.filter { !it.matched }
    val maxLayer = activeTiles.maxOfOrNull { it.layer } ?: 0
    val tileWidth = 48.dp
    val tileHeight = 56.dp
    val layerOffset = 4.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .semantics { contentDescription = boardDescription },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.pairs_progress, game.pairsMatched, game.level.pairCount),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val sorted = activeTiles.sortedWith(compareBy({ it.layer }, { it.row }, { it.col }))
            sorted.forEach { tile ->
                val isFree = MahjongEngine.isTileFree(game.tiles, tile.id)
                val isSelected = game.firstSelectionId == tile.id
                val alpha = when {
                    !isFree -> 0.45f
                    isSelected -> 1f
                    else -> 0.92f
                }
                val xOffset = tileWidth * tile.col * 0.85f + layerOffset * tile.layer
                val yOffset = tileHeight * tile.row * 0.75f - layerOffset * tile.layer

                MahjongTileCard(
                    tile = tile,
                    isFree = isFree,
                    isSelected = isSelected,
                    alpha = alpha,
                    onClick = { onTileClick(tile.id) },
                    modifier = Modifier
                        .offset(x = xOffset, y = yOffset)
                        .zIndex((maxLayer - tile.layer).toFloat())
                        .size(tileWidth, tileHeight)
                )
            }
        }
    }
}

@Composable
private fun MahjongTileCard(
    tile: MahjongTile,
    isFree: Boolean,
    isSelected: Boolean,
    alpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = MahjongPalette.labelForIndex(tile.symbolIndex)
    val shortLabel = label.take(3).uppercase()
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isFree -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    }

    Box(
        modifier = modifier
            .alpha(alpha)
            .clip(RoundedCornerShape(6.dp))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(6.dp)
            )
            .background(MahjongPalette.colorForIndex(tile.symbolIndex).copy(alpha = 0.85f))
            .clickable(enabled = isFree, onClick = onClick)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = shortLabel,
            color = MaterialTheme.colorScheme.onPrimary,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GameStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Text(
        text = "$label: $value",
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier
    )
}
