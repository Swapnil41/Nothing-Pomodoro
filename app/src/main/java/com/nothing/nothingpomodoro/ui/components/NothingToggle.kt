package com.nothing.nothingpomodoro.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.nothing.nothingpomodoro.ui.theme.PaperWhite
import com.nothing.nothingpomodoro.ui.theme.SettingsCardGrey

private val TrackWidth = 110.dp
private val TrackHeight = 68.dp
private val ThumbSize = 56.dp
private val ThumbPadding = 6.dp

@Composable
fun NothingToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) TrackWidth - ThumbSize - ThumbPadding else ThumbPadding,
        animationSpec = spring(),
        label = "toggleThumb"
    )

    Box(
        modifier = modifier
            .width(TrackWidth)
            .height(TrackHeight)
            .clip(RoundedCornerShape(TrackHeight / 2))
            .then(
                if (checked) {
                    Modifier.background(PaperWhite)
                } else {
                    Modifier
                        .background(SettingsCardGrey)
                        .border(2.dp, PaperWhite, RoundedCornerShape(TrackHeight / 2))
                }
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(ThumbSize)
                .clip(CircleShape)
                .background(if (checked) SettingsCardGrey else PaperWhite)
        )
    }
}
