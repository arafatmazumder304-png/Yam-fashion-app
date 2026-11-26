package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElegantBeige
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AnimatedBrandSplash(onFinished: () -> Unit) {
    val scale = remember { Animatable(0.86f) }
    val alpha = remember { Animatable(0f) }
    var showTagline by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        launch { alpha.animateTo(1f, tween(600)) }
        delay(350)
        showTagline = true
        delay(850)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
                .padding(32.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_maison_noir_mark),
                contentDescription = "Yam Fashion emblem",
                modifier = Modifier
                    .size(96.dp)
                    .clip(MaterialTheme.shapes.medium),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "YAM FASHION",
                style = MaterialTheme.typography.displayMedium.copy(
                    letterSpacing = 6.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = PureWhite
            )
            Spacer(modifier = Modifier.height(10.dp))
            AnimatedVisibility(visible = showTagline, enter = fadeIn(tween(400))) {
                Text(
                    text = "ARCHITECTURAL MINIMALISM • PARIS / DHAKA",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                    color = ElegantBeige
                )
            }
        }
    }
}

private data class OnboardingSlide(
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val imageRes: Int
)

@Composable
fun OnboardingScreen(onFinishOnboarding: () -> Unit) {
    val slides = remember {
        listOf(
            OnboardingSlide(
                eyebrow = "01 / ATELIER EDITION",
                title = "Sculpted Silhouettes.\nEnduring Fabrics.",
                subtitle = "Discover curated womenswear, tailored menswear, and architectural leather goods crafted in limited runs.",
                imageRes = R.drawable.img_hero_editorial
            ),
            OnboardingSlide(
                eyebrow = "02 / PRECISION FIT",
                title = "Curated Wardrobe\nBuilt Around You.",
                subtitle = "Filter seamlessly by silhouette, fabric palette, size availability, and live seasonal drops.",
                imageRes = R.drawable.img_collection_women
            ),
            OnboardingSlide(
                eyebrow = "03 / SEAMLESS DELIVERY",
                title = "Transparent Tracking\nTo Your Doorstep.",
                subtitle = "Real-time order updates, flexible COD or verified mobile wallet checkout, and effortless returns.",
                imageRes = R.drawable.img_collection_accessories
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize().background(DeepBlack)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val slide = slides[page]
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = slide.imageRes),
                    contentDescription = slide.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.28f),
                                    Color.Black.copy(alpha = 0.15f),
                                    Color.Black.copy(alpha = 0.86f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 120.dp)
                ) {
                    Surface(
                        color = ElegantBeige.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, ElegantBeige.copy(alpha = 0.6f)),
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = slide.eyebrow,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElegantBeige,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.displayMedium,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = slide.subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PureWhite.copy(alpha = 0.84f)
                    )
                }
            }
        }

        // Top Skip Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "YAM FASHION",
                style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 3.sp),
                color = PureWhite
            )
            TextButton(
                onClick = onFinishOnboarding,
                modifier = Modifier.testTag("onboarding_skip")
            ) {
                Text("SKIP", style = MaterialTheme.typography.labelLarge, color = PureWhite)
            }
        }

        // Bottom Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(slides.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(if (selected) 28.dp else 10.dp)
                            .clip(CircleShape)
                            .background(if (selected) ElegantBeige else PureWhite.copy(alpha = 0.35f))
                    )
                }
            }

            Button(
                onClick = {
                    if (pagerState.currentPage < slides.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onFinishOnboarding()
                    }
                },
                shape = MaterialTheme.shapes.extraSmall,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PureWhite,
                    contentColor = DeepBlack
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("onboarding_next")
            ) {
                Text(
                    text = if (pagerState.currentPage == slides.lastIndex) "ENTER ATELIER" else "NEXT",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
