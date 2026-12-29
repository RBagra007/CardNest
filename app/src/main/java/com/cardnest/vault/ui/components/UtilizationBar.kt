package com.cardnest.vault.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cardnest.vault.domain.model.UtilizationLevel
import com.cardnest.vault.ui.theme.UtilizationAmber
import com.cardnest.vault.ui.theme.UtilizationGreen
import com.cardnest.vault.ui.theme.UtilizationRed

fun utilizationColor(level: UtilizationLevel): Color = when (level) {
    UtilizationLevel.HEALTHY -> UtilizationGreen
    UtilizationLevel.CAUTION -> UtilizationAmber
    UtilizationLevel.HIGH -> UtilizationRed
}

fun utilizationStatusLabel(level: UtilizationLevel): String = when (level) {
    UtilizationLevel.HEALTHY -> "Healthy (<30%)"
    UtilizationLevel.CAUTION -> "Moderate (30–50%)"
    UtilizationLevel.HIGH -> "High (>50%)"
}

/**
 * Color-coded utilization bar:
 * - Green: < 30%
 * - Amber: 30% – 50%
 * - Red:   > 50%
 */
@Composable
fun UtilizationBar(
    percent: Double,
    level: UtilizationLevel,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    showHeader: Boolean = true
) {
    val targetFraction = (percent / 100.0).toFloat().coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(targetValue = targetFraction, label = "utilization")
    val barColor = utilizationColor(level)

    Column(modifier = modifier.fillMaxWidth()) {
        if (showHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = utilizationStatusLabel(level),
                    style = MaterialTheme.typography.labelLarge,
                    color = barColor,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = Formatters.percent(percent),
                    style = MaterialTheme.typography.titleMedium,
                    color = barColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}
