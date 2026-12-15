package com.apps.adrcotfas.goodtime

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.delay
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apps.adrcotfas.goodtime.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import com.apps.adrcotfas.goodtime.study.companionWallpaper

internal val startupWallpapers = listOf(
    "wallpaper",
    "morning",
    "sunset",
)

@Composable
internal fun StartupScreen(loading: Boolean, showIntro: Boolean, wallpaper: String) {
    var holding by remember { mutableStateOf(showIntro) }
    LaunchedEffect(Unit) {
        if (holding) {
            withFrameNanos { }
            delay(1_800)
            holding = false
        }
    }
    AnimatedVisibility(visible = loading || holding, exit = fadeOut(tween(500))) {
        BoxWithConstraints(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures { holding = false }
            },
        ) {
            val landscape = maxWidth > maxHeight
            val titleInset = if (landscape) maxWidth * 0.145f else 30.dp
            val titleTop = if (landscape) maxHeight * (if (wallpaper == "wallpaper") 0.32f else 0.18f) else 0.dp
            val paper = Color(0xFFFFF2E0)
            val context = LocalContext.current
            val illustration = remember(wallpaper) { companionWallpaper(context, wallpaper)?.asImageBitmap() }
            Image(
                painter = if (illustration != null) BitmapPainter(illustration) else painterResource(R.drawable.study_coast_night),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0.62f, -0.32f),
            )
            if (landscape && wallpaper != "wallpaper") {
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                    0f to Color(0x5514274A), 0.5f to Color.Transparent,
                )))
            }
            if (!landscape) {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    0.58f to Color.Transparent, 1f to Color(0xBC101939),
                )))
            }
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Column(
                    modifier = Modifier
                        .align(if (landscape) Alignment.TopStart else Alignment.BottomStart)
                        .padding(start = titleInset, top = titleTop, bottom = if (landscape) 0.dp else 48.dp),
                    verticalArrangement = Arrangement.spacedBy(19.dp),
                ) {
                    Text(
                        text = "霖汐",
                        color = paper,
                        fontSize = 42.sp,
                        lineHeight = 49.sp,
                        letterSpacing = 5.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(shadow = Shadow(Color(0xB3172736), Offset(0f, 2f), 8f)),
                    )
                    Box(Modifier.width(94.dp).height(1.dp).background(Brush.horizontalGradient(
                        listOf(Color.Transparent, paper, Color.Transparent),
                    )))
                }
            }
        }
    }
}
