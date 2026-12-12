package com.candidroll.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.candidroll.app.ui.theme.CandidColors

/**
 * Mechanical rolling-drum viewfinder exposure window displaying both REMAINING and SHOT count.
 */
@Composable
fun MechanicalCounter(
    remainingShots: Int,
    shotCount: Int,
    maxShots: Int,
    modifier: Modifier = Modifier
) {
    val digitColor = when {
        remainingShots == 0 -> CandidColors.ShutterCrimson
        remainingShots <= 4 -> CandidColors.AmberQuartz
        else -> CandidColors.IvoryText
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 124.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF030305),
                            Color(0xFF141419),
                            Color(0xFF050507)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF3A3A47), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${remainingShots.toString().padStart(2, '0')} LEFT",
                        color = digitColor,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        softWrap = false,
                        maxLines = 1
                    )
                    Text(
                        text = "REMAINING",
                        color = CandidColors.MutedSilver,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        letterSpacing = 0.8.sp,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .background(Color(0xFF282832))
                        .padding(horizontal = 0.5.dp, vertical = 10.dp)
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${shotCount.toString().padStart(2, '0')}/$maxShots",
                        color = CandidColors.AmberGlow,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        softWrap = false,
                        maxLines = 1
                    )
                    Text(
                        text = "SHOT",
                        color = CandidColors.MutedSilver,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        letterSpacing = 0.8.sp,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
