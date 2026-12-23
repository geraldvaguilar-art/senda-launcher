package app.senda.launcher.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/**
 * Vertical A–Z rail. Sliding the thumb over it picks a letter; the letters around the finger
 * swell and lean towards the screen so the current one is easy to see under the thumb.
 */
@Composable
fun AlphabetRail(
    letters: List<Char>,
    onScrub: (Char) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
    onLeftEdge: Boolean = false,
) {
    val haptics = LocalHaptics.current
    val currentHaptics by rememberUpdatedState(haptics)
    var active by remember { mutableIntStateOf(-1) }
    var heightPx by remember { mutableIntStateOf(1) }
    val currentLetters by rememberUpdatedState(letters)
    val currentOnScrub by rememberUpdatedState(onScrub)
    val currentOnScrubEnd by rememberUpdatedState(onScrubEnd)
    val accent = MaterialTheme.colorScheme.primary

    // Compact rail, like a short ladder in the lower half of the screen where the thumb rests.
    BoxWithConstraints(
        modifier
            .width(56.dp)
            .fillMaxHeight(),
        contentAlignment = Alignment.BottomCenter,
    ) {
    val bottomGap = 120.dp
    val letterHeight = ((maxHeight - bottomGap - 96.dp) / letters.size.coerceAtLeast(1)).coerceAtMost(21.dp)
    Column(
        Modifier
            .navigationBarsPadding()
            .padding(bottom = bottomGap)
            .onSizeChanged { heightPx = it.height.coerceAtLeast(1) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()

                    fun select(y: Float) {
                        val count = currentLetters.size
                        if (count == 0) return
                        val index = (y / heightPx * count).toInt().coerceIn(0, count - 1)
                        if (index != active) {
                            active = index
                            currentHaptics?.tick()
                            currentOnScrub(currentLetters[index])
                        }
                    }

                    select(down.position.y)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        select(change.position.y)
                    }
                    active = -1
                    currentOnScrubEnd()
                }
            },
    ) {
        letters.forEachIndexed { index, letter ->
            val distance = if (active < 0) Float.MAX_VALUE else abs(index - active).toFloat()
            val strength = (1f - distance / 3.5f).coerceAtLeast(0f)
            val anim = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            val scale by animateFloatAsState(1f + strength * 1.2f, anim, label = "scale")
            val lean by animateFloatAsState(strength, anim, label = "lean")
            Box(
                Modifier
                    .height(letterHeight)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = (if (onLeftEdge) 1f else -1f) * lean * 44.dp.toPx()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter.toString(),
                    fontSize = 16.sp,
                    fontWeight = if (index == active) FontWeight.Bold else FontWeight.Medium,
                    color = if (index == active) accent else LocalContentColor.current.copy(alpha = 0.9f),
                )
            }
        }
    }
}
}
