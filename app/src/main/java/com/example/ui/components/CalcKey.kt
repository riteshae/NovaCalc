package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily

enum class CalcKeyVariant {
    NUMBER,
    FUNCTION,
    OPERATOR,
    EQUALS,
    UTILITY,
    ACTIVE_TOGGLE
}

@Composable
fun CalcKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: CalcKeyVariant = CalcKeyVariant.NUMBER,
    fontSize: TextUnit = 22.sp,
    cornerRadius: Dp = 18.dp,
    enabled: Boolean = true,
    useMono: Boolean = false,
    tag: String = "key_${label.lowercase()}"
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.65f),
        label = "key_scale"
    )

    val cs = MaterialTheme.colorScheme
    val (bg, fg) = when (variant) {
        CalcKeyVariant.NUMBER -> cs.surfaceContainerHigh to cs.onSurface
        CalcKeyVariant.FUNCTION -> cs.surfaceContainer to cs.onSurfaceVariant
        CalcKeyVariant.OPERATOR -> cs.primaryContainer to cs.onPrimaryContainer
        CalcKeyVariant.EQUALS -> cs.primary to cs.onPrimary
        CalcKeyVariant.UTILITY -> cs.secondaryContainer to cs.onSecondaryContainer
        CalcKeyVariant.ACTIVE_TOGGLE -> cs.secondary to cs.onSecondary
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(cornerRadius),
        color = if (enabled) bg else bg.copy(alpha = 0.35f),
        contentColor = if (enabled) fg else fg.copy(alpha = 0.35f),
        tonalElevation = if (variant == CalcKeyVariant.NUMBER) 1.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = label,
                fontSize = fontSize,
                fontWeight = if (variant == CalcKeyVariant.EQUALS || variant == CalcKeyVariant.OPERATOR) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Medium
                },
                fontFamily = if (useMono) JetBrainsMonoFontFamily else MaterialTheme.typography.titleLarge.fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}
