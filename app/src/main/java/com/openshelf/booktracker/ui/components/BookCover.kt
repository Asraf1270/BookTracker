package com.openshelf.booktracker.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.openshelf.booktracker.util.ImageUtils

/**
 * A book cover with a soft layered shadow and a subtle inner scrim.
 * When no photo exists, renders an elegant serif monogram with a gold rule.
 */
@Composable
fun BookCover(
    coverColor: Long,
    coverImageUri: String?,
    title: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    showShadow: Boolean = true
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseColor = Color(coverColor)
    val coverBrush = Brush.verticalGradient(
        colors = listOf(
            baseColor.copy(alpha = 1f),
            baseColor.copy(alpha = 0.82f)
        )
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = if (showShadow) 9.dp else 0.dp,
                shape = shape,
                clip = false
            )
            .clip(shape)
            .background(coverBrush),
        contentAlignment = Alignment.Center
    ) {
        if (ImageUtils.exists(coverImageUri)) {
            AsyncImage(
                model = coverImageUri,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Gentle bottom scrim for depth beneath overlay content
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                baseColor.copy(alpha = 0.22f)
                            )
                        )
                    )
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title.firstOrNull()?.uppercase() ?: "?",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                // Gold rule under the monogram
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(2.dp)
                        .background(
                            com.openshelf.booktracker.ui.theme.GoldDark.copy(alpha = 0.9f)
                        )
                )
            }
        }
    }
}