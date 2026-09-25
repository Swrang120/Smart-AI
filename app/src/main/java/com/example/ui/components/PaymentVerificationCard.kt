package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuraAccentAmber
import com.example.ui.theme.AuraPrimary
import com.example.ui.theme.AuraSubtext

/**
 * Renders extracted payment OCR information.
 * Explicitly separates visible screenshot extraction from actual payment provider verification.
 * Masks sensitive identifiers by default with an unmask toggle.
 */
@Composable
fun PaymentVerificationCard(
    utrNumber: String?,
    amount: String?,
    date: String?,
    receiver: String?,
    paymentStatus: String = "OCR_EXTRACTED",
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    var isUtrUnmasked by remember { mutableStateOf(false) }

    val rawUtr = utrNumber ?: ""
    val maskedUtr = if (rawUtr.length > 6) {
        "•••• •••• " + rawUtr.takeLast(4)
    } else {
        rawUtr.ifBlank { "Extraction in progress..." }
    }
    val displayedUtr = if (isUtrUnmasked || rawUtr.isBlank()) rawUtr.ifBlank { "Extraction in progress..." } else maskedUtr

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("payment_verification_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    AuraAccentAmber.copy(alpha = 0.5f),
                    AuraPrimary.copy(alpha = 0.3f)
                )
            )
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(AuraAccentAmber.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = "Payment OCR Receipt",
                            tint = AuraAccentAmber,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Screenshot OCR Extraction",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Visible metadata transcribed",
                            fontSize = 11.sp,
                            color = AuraSubtext
                        )
                    }
                }

                // Status Badge - clearly notes Pending Verification
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AuraAccentAmber.copy(alpha = 0.18f))
                        .border(0.8.dp, AuraAccentAmber.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = null,
                            tint = AuraAccentAmber,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Pending Provider Verification",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AuraAccentAmber
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(10.dp))

            // UTR / UPI Transaction ID Row with Masking
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "EXTRACTED UTR / REFERENCE",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = AuraSubtext
                    )
                    Text(
                        text = displayedUtr,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (rawUtr.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { isUtrUnmasked = !isUtrUnmasked },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isUtrUnmasked) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isUtrUnmasked) "Mask UTR" else "Unmask UTR",
                                tint = AuraSubtext,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(rawUtr))
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy UTR",
                                tint = AuraSubtext,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Amount, Date, Receiver Grid
            if (!amount.isNullOrBlank() || !date.isNullOrBlank() || !receiver.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (!amount.isNullOrBlank()) {
                        Column {
                            Text(
                                text = "DISPLAYED AMOUNT",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AuraSubtext
                            )
                            Text(
                                text = amount,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (!date.isNullOrBlank()) {
                        Column {
                            Text(
                                text = "DISPLAYED DATE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AuraSubtext
                            )
                            Text(
                                text = date,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (!receiver.isNullOrBlank()) {
                        Column {
                            Text(
                                text = "RECEIVER",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AuraSubtext
                            )
                            Text(
                                text = receiver,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Note: Image OCR transcribes visible details. Actual payment confirmation requires banking / gateway provider reconciliation.",
                fontSize = 10.sp,
                lineHeight = 14.sp,
                color = AuraSubtext
            )
        }
    }
}
