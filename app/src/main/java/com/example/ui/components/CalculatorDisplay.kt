package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.AngleMode
import com.example.calculator.CalcErrorType
import com.example.ui.theme.LocalCalculatorColors
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun CalculatorDisplay(
  formattedExpression: String,
  previousExpression: String,
  livePreview: String,
  errorType: CalcErrorType?,
  justEvaluated: Boolean,
  angleMode: AngleMode,
  showAngleBadge: Boolean,
  onToggleAngleMode: () -> Unit,
  onCopyResult: () -> Unit,
  modifier: Modifier = Modifier,
  compactHeight: Boolean = false,
) {
  val calcColors = LocalCalculatorColors.current
  val scrollState = rememberScrollState()

  LaunchedEffect(formattedExpression) {
    scrollState.animateScrollTo(scrollState.maxValue)
  }

  val baseMaxSize = if (compactHeight) 40f else 56f
  val targetFontSize = when {
    formattedExpression.length <= 8 -> baseMaxSize
    formattedExpression.length <= 12 -> baseMaxSize * 0.80f
    formattedExpression.length <= 18 -> baseMaxSize * 0.64f
    else -> baseMaxSize * 0.50f
  }.coerceAtLeast(24f)

  val animatedFontSize by animateFloatAsState(
    targetValue = targetFontSize,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "display_font_size",
  )

  val errorMessage = when (errorType) {
    CalcErrorType.DIVIDE_BY_ZERO -> stringResource(R.string.error_divide_by_zero)
    CalcErrorType.INVALID_EXPRESSION -> stringResource(R.string.error_invalid_expression)
    CalcErrorType.DOMAIN_ERROR -> stringResource(R.string.error_domain)
    CalcErrorType.OVERFLOW -> stringResource(R.string.error_overflow)
    null -> null
  }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    color = calcColors.displayCard,
    border = BorderStroke(1.dp, calcColors.displayBorder),
    tonalElevation = 1.dp,
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .drawBehind {
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(calcColors.accentGlow, Color.Transparent),
              center = Offset(size.width * 0.92f, size.height * 0.12f),
              radius = size.maxDimension * 0.55f,
            ),
          )
        }
        .padding(
          horizontal = 20.dp,
          vertical = if (compactHeight) 12.dp else 18.dp,
        ),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // Subtle status row inside the display
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          AnimatedVisibility(
            visible = showAngleBadge,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            Surface(
              onClick = onToggleAngleMode,
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.secondaryContainer,
              modifier = Modifier.testTag("angle_mode_badge"),
            ) {
              Text(
                text = if (angleMode == AngleMode.DEG) {
                  stringResource(R.string.mode_deg)
                } else {
                  stringResource(R.string.mode_rad)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }

          if (!showAngleBadge) {
            Spacer(modifier = Modifier.size(1.dp))
          }

          AnimatedVisibility(
            visible = formattedExpression.isNotEmpty() && errorType == null,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            IconButton(
              onClick = onCopyResult,
              modifier = Modifier
                .size(36.dp)
                .testTag("copy_result_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = stringResource(R.string.cd_copy_result),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.weight(1f, fill = true))

        // Previous expression after pressing equals
        AnimatedContent(
          targetState = previousExpression,
          transitionSpec = {
            (fadeIn() + slideInVertically { it / 2 }) togetherWith (fadeOut() + slideOutVertically { -it / 2 })
          },
          label = "prev_expression",
        ) { prevExpr ->
          Text(
            text = prevExpr,
            style = MaterialTheme.typography.titleMedium.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.End,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("previous_expression_text"),
          )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Primary expression / evaluated answer
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
          contentAlignment = Alignment.CenterEnd,
        ) {
          val displayText = formattedExpression.ifEmpty { "0" }
          val textColor = when {
            errorType != null -> MaterialTheme.colorScheme.error
            formattedExpression.isEmpty() -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            justEvaluated -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
          }
          Text(
            text = displayText,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = if (justEvaluated) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = animatedFontSize.sp,
            lineHeight = (animatedFontSize * 1.12f).sp,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.testTag("main_display_text"),
          )
        }

        Spacer(modifier = Modifier.height(if (compactHeight) 4.dp else 8.dp))

        // Live preview or inline error pill
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(if (compactHeight) 28.dp else 34.dp),
          contentAlignment = Alignment.CenterEnd,
        ) {
          if (errorMessage != null) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.errorContainer,
              modifier = Modifier.testTag("error_banner"),
            ) {
              Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
              )
            }
          } else {
            AnimatedContent(
              targetState = livePreview,
              transitionSpec = { fadeIn() togetherWith fadeOut() },
              label = "live_preview",
            ) { preview ->
              if (preview.isNotEmpty()) {
                Text(
                  text = "= $preview",
                  style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = if (compactHeight) 20.sp else 24.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.testTag("live_preview_text"),
                )
              }
            }
          }
        }
      }
    }
  }
}
