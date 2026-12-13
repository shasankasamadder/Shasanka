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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.AppConfig
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueContainer
import com.example.ui.theme.CharcoalPrimary
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftCardSurface
import com.example.ui.theme.SuccessGreen

/**
 * Dedicated bottom advertisement banner container placed below each public post card.
 * Structured for drop-in Google AdMob BannerView (AdView) integration; renders a clean,
 * clearly labeled live-ready Ad placeholder until production AdMob App ID & Ad Unit ID are configured.
 */
@Composable
fun AdMobBannerSlot(
    postId: String,
    impressions: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admob_banner_slot_$postId")
            .clip(RoundedCornerShape(14.dp))
            .background(PureWhite)
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(BrandBlueContainer)
                    .border(1.dp, BrandBlueBorder, RoundedCornerShape(9.dp)),
            ) {
                Icon(
                    imageVector = Icons.Filled.Campaign,
                    contentDescription = "Sponsored Ad Banner",
                    tint = BrandBlue,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "AD",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BrandBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(BrandBlueContainer)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.ad_placeholder_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = CharcoalPrimary,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "AdMob Unit: ${AppConfig.ADMOB_BANNER_UNIT_ID.takeLast(14)} • Monetizing",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(SoftCardSurface)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = "$impressions imp",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = SuccessGreen,
            )
            Text(
                text = "+₹${AppConfig.AD_IMPRESSION_CREDIT_INR}/imp",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted,
            )
        }
    }
}
