package com.example.tamisknits.features.authentication.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.tamisknits.theme.AppColors
import com.example.tamisknits.theme.AppShapes
import com.example.tamisknits.theme.AppTextStyles
import com.example.tamisknits.ui.components.StatusBarIcons

private val FormMaxWidth = 460.dp

// Burgundy band with the logo, and a white sheet with the form that fills the rest of the screen.
// The whole page scrolls (so small phones with the keyboard open can reach every field), and on
// tall screens the footer sits at the bottom of the sheet.
@Composable
fun AuthScaffold(
    title: String,
    subtitle: String,
    heroHeight: Dp,
    logoWidth: Dp,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    footer: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    // Light icons on the burgundy status bar, dark ones on the white sheet behind the nav bar.
    StatusBarIcons(dark = false, navigationDark = true)

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.BrandBurgundy)
            .imePadding()
    ) {
        val sheetMinHeight = (maxHeight - statusBarTop - (heroHeight - AuthSheetOverlap))
            .coerceAtLeast(0.dp)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            AuthHero(
                height = heroHeight,
                logoWidth = logoWidth,
                onBack = onBack,
                modifier = Modifier.statusBarsPadding()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = sheetMinHeight)
                    .background(AppColors.Surface, AppShapes.Sheet)
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    Modifier
                        .widthIn(max = FormMaxWidth)
                        .fillMaxWidth()
                ) {
                    Text(title, style = AppTextStyles.Title)
                    Spacer(Modifier.height(6.dp))
                    Text(subtitle, style = AppTextStyles.BodySmall)
                    Spacer(Modifier.height(24.dp))
                    content()
                }

                Column(
                    Modifier
                        .widthIn(max = FormMaxWidth)
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    footer()
                }
            }
        }
    }
}
