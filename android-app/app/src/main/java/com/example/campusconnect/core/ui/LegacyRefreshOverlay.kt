package com.example.campusconnect.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.campusconnect.R

@Composable
fun LegacyRefreshOverlay(visible: Boolean, modifier: Modifier = Modifier) {
    if (!visible) return

    val composition = rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.refresh_anim))
    val progress = animateLottieCompositionAsState(
        composition = composition.value,
        iterations = LottieConstants.IterateForever
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x66000000)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            LottieAnimation(
                composition = composition.value,
                progress = { progress.value },
                modifier = Modifier.size(120.dp)
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = "Refreshing...",
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}
