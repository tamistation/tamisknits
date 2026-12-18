package com.example.tamisknits.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.tamisknits.features.client.common.ClientFormat
import com.example.tamisknits.models.RequestTimelineEntry
import com.example.tamisknits.theme.AppColors
import com.example.tamisknits.theme.AppTextStyles

// Vertical list of status steps with dates, used by the custom request details screens.
@Composable
fun RequestTimeline(entries: List<RequestTimelineEntry>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        entries.forEachIndexed { index, entry ->
            Row(verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .padding(top = 3.dp)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (entry.done) AppColors.Terracotta else AppColors.Surface)
                            .border(
                                2.dp,
                                if (entry.done) AppColors.Terracotta else AppColors.Outline,
                                CircleShape
                            )
                    )
                    if (index < entries.lastIndex) {
                        Box(
                            Modifier
                                .width(2.dp)
                                .height(28.dp)
                                .background(
                                    if (entries[index + 1].done) AppColors.Terracotta
                                    else AppColors.Outline
                                )
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        entry.label,
                        style = if (entry.done) AppTextStyles.Label
                        else AppTextStyles.Label.copy(color = AppColors.TextMuted)
                    )
                    if (entry.done && entry.at > 0L) {
                        Text(ClientFormat.dateTime(entry.at), style = AppTextStyles.Caption)
                    }
                }
            }
        }
    }
}
