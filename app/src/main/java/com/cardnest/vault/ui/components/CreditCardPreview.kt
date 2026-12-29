package com.cardnest.vault.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardnest.vault.domain.model.CardColorPreset
import com.cardnest.vault.domain.model.CardNetwork
import com.cardnest.vault.domain.model.CreditCard

/**
 * Sleek physical credit-card preview styled with the card's custom bank color preset.
 * Always displays only the masked number (last 4 digits) unless [revealFullNumber] is explicitly true.
 */
@Composable
fun CreditCardPreview(
    bankName: String,
    nickname: String,
    cardholderName: String,
    displayNumber: String,
    expiryText: String,
    network: CardNetwork,
    colorPreset: CardColorPreset,
    modifier: Modifier = Modifier,
    badgeLabel: String? = null,
    onClick: (() -> Unit)? = null
) {
    val startColor = Color(colorPreset.startColorArgb)
    val endColor = Color(colorPreset.endColorArgb)
    val accentColor = Color(colorPreset.accentColorArgb)

    val cardContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(startColor, endColor)
                    )
                )
        ) {
            // Subtle decorative geometric glow in top-right corner
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .align(Alignment.TopEnd)
                    .padding(0.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header: Bank name / nickname + network badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bankName.ifBlank { "BANK" }.uppercase(),
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.labelLarge,
                            letterSpacing = 1.2.sp,
                            maxLines = 1
                        )
                        Text(
                            text = nickname.ifBlank { "Card Vault" },
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    if (badgeLabel != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.28f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = badgeLabel,
                                color = accentColor,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Contactless,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Chip + Card Number
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.SimCard,
                            contentDescription = null,
                            tint = Color(0xFFFDE68A).copy(alpha = 0.9f),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.Contactless,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = displayNumber,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        letterSpacing = 1.6.sp,
                        maxLines = 1
                    )
                }

                // Footer: Cardholder, Expiry, Network mark
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CARD HOLDER",
                            color = Color.White.copy(alpha = 0.58f),
                            fontSize = 9.sp,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = cardholderName.ifBlank { "YOUR NAME" }.uppercase(),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "VALID THRU",
                            color = Color.White.copy(alpha = 0.58f),
                            fontSize = 9.sp,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = expiryText,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(18.dp))

                    Text(
                        text = network.badgeText,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }

    val shape = RoundedCornerShape(20.dp)
    if (onClick != null) {
        Card(
            onClick = onClick,
            shape = shape,
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(1.586f) // ISO/IEC 7810 ID-1 credit card ratio
        ) {
            cardContent()
        }
    } else {
        Card(
            shape = shape,
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(1.586f)
        ) {
            cardContent()
        }
    }
}

@Composable
fun CreditCardPreview(
    card: CreditCard,
    modifier: Modifier = Modifier,
    revealFullNumber: Boolean = false,
    badgeLabel: String? = null,
    onClick: (() -> Unit)? = null
) {
    CreditCardPreview(
        bankName = card.bankName,
        nickname = card.nickname,
        cardholderName = card.cardholderName,
        displayNumber = if (revealFullNumber) card.formattedFullNumber else card.maskedNumber,
        expiryText = card.formattedExpiry,
        network = card.network,
        colorPreset = card.colorPreset,
        modifier = modifier,
        badgeLabel = badgeLabel,
        onClick = onClick
    )
}
