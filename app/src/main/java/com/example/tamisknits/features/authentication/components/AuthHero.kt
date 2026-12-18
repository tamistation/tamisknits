package com.example.tamisknits.features.authentication.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.tamisknits.R
import com.example.tamisknits.theme.AppColors

// How far the white sheet slides up over the burgundy band.
internal val AuthSheetOverlap = 30.dp

// Burgundy band with the logo. [height] is the band height below the status bar, including the
// part the sheet overlaps, so the logo is centred in the visible burgundy.
@Composable
internal fun AuthHero(
    height: Dp,
    logoWidth: Dp,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height - AuthSheetOverlap)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TamisLogo(width = logoWidth)
        }
        if (onBack != null) {
            AuthBackButton(
                onClick = onBack,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp)
            )
        }
    }
}

// logotamisknitss.png is a full 1080x1920 burgundy splash with the lettering in the middle.
// Its background is exactly BrandBurgundy, so we show only the lettering area, scaled so the
// lettering is [width] wide; the file itself is left untouched.
private object LogoArtwork {
    const val IMAGE_W = 1080f
    const val IMAGE_H = 1920f

    // Lettering bounds in image pixels, with a few pixels of margin for anti-aliasing.
    const val LEFT = 262f
    const val TOP = 831f
    const val RIGHT = 834f
    const val BOTTOM = 1028f
    const val LETTERING_W = 560f // 268..828, the width the logo is sized by
}

@Composable
private fun TamisLogo(width: Dp) {
    val dpPerPx = width / LogoArtwork.LETTERING_W
    val cropW = dpPerPx * (LogoArtwork.RIGHT - LogoArtwork.LEFT)
    val cropH = dpPerPx * (LogoArtwork.BOTTOM - LogoArtwork.TOP)
    // requiredSize centres the full image on the crop box; shift it so the lettering is centred.
    val shiftX = dpPerPx * (LogoArtwork.IMAGE_W / 2 - (LogoArtwork.LEFT + LogoArtwork.RIGHT) / 2)
    val shiftY = dpPerPx * (LogoArtwork.IMAGE_H / 2 - (LogoArtwork.TOP + LogoArtwork.BOTTOM) / 2)

    Box(
        Modifier
            .size(cropW, cropH)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.logotamisknitss),
            contentDescription = "Tamis Knits",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .requiredSize(dpPerPx * LogoArtwork.IMAGE_W, dpPerPx * LogoArtwork.IMAGE_H)
                .offset(shiftX, shiftY)
        )
    }
}

@Composable
private fun AuthBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .border(1.5.dp, AppColors.OnBrand.copy(alpha = 0.55f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Rounded.ChevronLeft,
            contentDescription = "Back to log in",
            tint = AppColors.OnBrand
        )
    }
}
