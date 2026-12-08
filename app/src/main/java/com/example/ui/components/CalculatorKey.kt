package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalCalculatorColors
import com.example.ui.theme.SpaceGroteskFontFamily

enum class KeyStyle {
  DIGIT,
  UTILITY,
  OPERATOR,
  SCIENTIFIC,
  EQUALS,
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalculatorKey(
  label: String,
  style: KeyStyle,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  contentDescription: String = label,
  icon: ImageVector? = null,
  onLongClick: (() -> Unit)? = null,
  isCompact: Boolean = false,
  fontSizeOverride: TextUnit? = null,
  restingCornerRadius: Dp = if (style == KeyStyle.SCIENTIFIC) 16.dp else 26.dp,
) {
  val calcColors = LocalCalculatorColors.current
  val haptics = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.92f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessHigh,
    ),
    label = "key_scale",
  )

  val cornerRadius by animateDpAsState(
    targetValue = if (isPressed) (restingCornerRadius * 0.62f).coerceAtLeast(10.dp) else restingCornerRadius,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessHigh,
    ),
    label = "key_corner",
  )

  val targetContainerColor = when (style) {
    KeyStyle.DIGIT -> calcColors.digitKey
    KeyStyle.UTILITY -> calcColors.utilityKey
    KeyStyle.OPERATOR -> calcColors.operatorKey
    KeyStyle.SCIENTIFIC -> calcColors.scientificKey
    KeyStyle.EQUALS -> calcColors.equalsKey
  }

  val targetContentColor = when (style) {
    KeyStyle.DIGIT -> calcColors.digitKeyContent
    KeyStyle.UTILITY -> calcColors.utilityKeyContent
    KeyStyle.OPERATOR -> calcColors.operatorKeyContent
    KeyStyle.SCIENTIFIC -> calcColors.scientificKeyContent
    KeyStyle.EQUALS -> calcColors.equalsKeyContent
  }

  val containerColor by animateColorAsState(targetValue = targetContainerColor, label = "key_bg")
  val contentColor by animateColorAsState(targetValue = targetContentColor, label = "key_fg")

  val border = if (style == KeyStyle.DIGIT) {
    BorderStroke(1.dp, calcColors.digitKeyBorder)
  } else {
    null
  }

  val shape = RoundedCornerShape(cornerRadius)
  val textSize = fontSizeOverride ?: when {
    style == KeyStyle.SCIENTIFIC -> if (isCompact) 14.sp else 16.sp
    style == KeyStyle.OPERATOR || style == KeyStyle.EQUALS -> if (isCompact) 24.sp else 28.sp
    label.length >= 2 -> if (isCompact) 18.sp else 21.sp
    else -> if (isCompact) 22.sp else 26.sp
  }

  Surface(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(shape)
      .testTag(testTag)
      .semantics { this.contentDescription = contentDescription }
      .combinedClickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = true, color = contentColor.copy(alpha = 0.2f)),
        role = Role.Button,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onClick()
        },
        onLongClick = onLongClick?.let { longAction ->
          {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            longAction()
          }
        },
      ),
    shape = shape,
    color = containerColor,
    contentColor = contentColor,
    border = border,
    tonalElevation = if (style == KeyStyle.DIGIT) 1.dp else 0.dp,
    shadowElevation = if (style == KeyStyle.EQUALS) 4.dp else 0.dp,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 4.dp),
      contentAlignment = Alignment.Center,
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = Color.Unspecified.takeIf { false } ?: contentColor,
        )
      } else {
        Text(
          text = label,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = when (style) {
            KeyStyle.OPERATOR, KeyStyle.EQUALS -> FontWeight.SemiBold
            KeyStyle.SCIENTIFIC -> FontWeight.Medium
            else -> FontWeight.Medium
          },
          fontSize = textSize,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Clip,
        )
      }
    }
  }
}
