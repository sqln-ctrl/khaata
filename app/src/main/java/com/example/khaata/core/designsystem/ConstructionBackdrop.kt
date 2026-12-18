package com.example.khaata.core.designsystem

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.khaata.R

/** Decorative artwork; it contains no project data and never intercepts input. */
@Composable
fun ConstructionBackdrop(modifier: Modifier = Modifier) {
    val motion = rememberInfiniteTransition(label = "construction backdrop")
    val craneOffset by motion.animateFloat(
        initialValue = -2f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(5000), RepeatMode.Reverse), label = "crane",
    )
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.bg_construction_reference),
            contentDescription = null,
            colorFilter = ColorFilter.tint(KhaataPrimary),
            modifier = Modifier.fillMaxSize().scale(1.12f).alpha(0.18f),
            contentScale = ContentScale.Fit,
        )
        Image(
            painter = painterResource(R.drawable.bg_construction_crane),
            contentDescription = null,
            colorFilter = ColorFilter.tint(KhaataPrimary),
            modifier = Modifier.fillMaxSize().scale(1.12f).offset(x = craneOffset.dp).alpha(0.18f),
            contentScale = ContentScale.Fit,
        )
        Image(
            painter = painterResource(R.drawable.bg_construction_truck),
            contentDescription = null,
            colorFilter = ColorFilter.tint(KhaataPrimary),
            modifier = Modifier.align(Alignment.Center).offset(x = (-maxWidth * 0.26f), y = (maxWidth * 0.48f))
                .size(maxWidth * 0.47f).alpha(0.18f),
            contentScale = ContentScale.Fit,
        )
    }
}
