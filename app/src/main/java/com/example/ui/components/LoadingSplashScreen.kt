package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.R

@Composable
fun LoadingSplashScreen(
    modifier: Modifier = Modifier
) {
    val backdropBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFFDFCF9),
            Color(0xFFF4F1E8)
        )
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(backdropBrush)
            .testTag("loading_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        val isPortrait = maxHeight >= maxWidth
        Image(
            painter = painterResource(id = R.drawable.splash_railway_schematics),
            contentDescription = "Railway Schematics App loading screen",
            contentScale = if (isPortrait) ContentScale.Crop else ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}
