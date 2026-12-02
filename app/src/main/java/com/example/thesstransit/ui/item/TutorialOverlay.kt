package com.example.thesstransit.ui.item

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.thesstransit.ui.data.TutorialPages
import com.example.thesstransit.ui.data.TutorialState

@Composable
fun TutorialOverlay(
    tutorialState: TutorialState,
    onSkip: () -> Unit,
    onNext: () -> Unit
) {
    val page = tutorialState.currentPage
    val targetRect = tutorialState.targets[page.target]?.rect

    var overlayOffset by remember { mutableStateOf(Offset.Zero) }
    var overlaySize by remember { mutableStateOf(IntSize.Zero) }

    val localRect = targetRect?.translate(-overlayOffset)
    val hasTarget = tutorialState.ready && localRect != null

    var shownRect by remember { mutableStateOf(Rect.Zero) }
    LaunchedEffect(localRect, tutorialState.ready) {
        if (tutorialState.ready && localRect != null) shownRect = localRect
    }

    val holeAlpha by animateFloatAsState(
        targetValue = if (hasTarget) 1f else 0f,
        animationSpec = tween(200),
        label = "HoleAlpha"
    )

    val transition = rememberInfiniteTransition(label = "TutorialFlow")
    val glowAlpha by transition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.40f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "Glow"
    )
    val primary = MaterialTheme.colorScheme.primary

    val spaceAbove = shownRect.top
    val spaceBelow = overlaySize.height - shownRect.bottom
    val cardBias by animateFloatAsState(
        targetValue = if (spaceBelow >= spaceAbove) 1f else -1f,
        animationSpec = tween(400),
        label = "CardBias"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                overlayOffset = it.positionInRoot()
                overlaySize = it.size
            }
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            drawRect(Color.Black.copy(alpha = 0.32f))

            val spotlight = shownRect.inflate(10.dp.toPx())
            val corner = CornerRadius(28.dp.toPx())

            drawRoundRect(
                color = Color.Black.copy(alpha = holeAlpha),
                topLeft = spotlight.topLeft,
                size = spotlight.size,
                cornerRadius = corner,
                blendMode = BlendMode.DstOut
            )
            drawRoundRect(
                color = primary.copy(alpha = glowAlpha * holeAlpha),
                topLeft = spotlight.topLeft,
                size = spotlight.size,
                cornerRadius = corner,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = BiasAlignment(0f, cardBias)
        ) {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(400)) + scaleIn(initialScale = 0.96f, animationSpec = tween(400))
            ) {
                TutorialCard(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 32.dp),
                    step = tutorialState.currentStep,
                    onNext = onNext,
                    onSkip = onSkip
                )
            }
        }
    }
}

@Composable
fun TutorialCard(
    modifier: Modifier = Modifier,
    step: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {

    val page = TutorialPages[step]

    Surface(
        shadowElevation = 18.dp,
        shape = RoundedCornerShape(28.dp),
        modifier = modifier.fillMaxWidth(),
        tonalElevation = 10.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = TutorialPages[step].icon,
                        contentDescription = null,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = stringResource(page.titleRes),
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )

                    Text(
                        text = "${step + 1} / ${TutorialPages.size}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            TutorialProgress(
                current = step,
                total = TutorialPages.size
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(page.descriptionRes),
                lineHeight = 22.sp,
                fontSize = 15.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row {

                if (step != TutorialPages.lastIndex) {
                    TextButton(
                        onClick = onSkip
                    ) {
                        Text("Παράβλεψη")
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                FilledTonalButton(
                    onClick = onNext
                ) {
                    Text(
                        if (step == TutorialPages.lastIndex)
                            "Τέλος"
                        else
                            "Επόμενο"
                    )
                }
            }
        }
    }
}

@Composable
fun TutorialProgress(
    current: Int,
    total: Int
) {
    Column {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(total) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(100))
                        .background(
                            if (index <= current)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.surfaceVariant
                        )
                )
            }
        }

//        Spacer( modifier = Modifier.height(10.dp) )
//
//        Text(
//            text = "${current + 1} / $total",
//            fontSize = 12.sp,
//            color = MaterialTheme.colorScheme.onSurfaceVariant
//        )
    }
}