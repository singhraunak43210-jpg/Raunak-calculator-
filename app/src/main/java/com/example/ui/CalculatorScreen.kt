package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.AngleMode
import com.example.calculator.CalculatorUiState
import com.example.calculator.HistoryEntry
import com.example.ui.components.CalculatorDisplay
import com.example.ui.components.CalculatorKey
import com.example.ui.components.HistoryPanel
import com.example.ui.components.KeyStyle
import com.example.ui.theme.LocalCalculatorColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
  state: CalculatorUiState,
  isDarkTheme: Boolean,
  onDigit: (Char) -> Unit,
  onDecimal: () -> Unit,
  onOperator: (Char) -> Unit,
  onPercent: () -> Unit,
  onSmartParenthesis: () -> Unit,
  onNegate: () -> Unit,
  onFunction: (String) -> Unit,
  onConstant: (String) -> Unit,
  onFactorial: () -> Unit,
  onBackspace: () -> Unit,
  onClear: () -> Unit,
  onEquals: () -> Unit,
  onToggleAngleMode: () -> Unit,
  onToggleScientific: () -> Unit,
  onToggleTheme: () -> Unit,
  onSelectHistoryItem: (HistoryEntry, Boolean) -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showHistorySheet by rememberSaveable { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current

  val copyValueToClipboard: () -> Unit = {
    val valueToCopy = state.formattedExpression.ifEmpty { "0" }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Calculation", valueToCopy))
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(context.getString(R.string.copied_to_clipboard, valueToCopy))
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      val isWideExpanded = maxWidth >= 840.dp
      val isLandscapeShort = maxHeight < 520.dp && maxWidth > maxHeight

      if (isWideExpanded) {
        // Expanded tablet / foldable dual-pane layout: Studio + persistent History pane
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
          Column(
            modifier = Modifier
              .weight(1.35f)
              .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CalculatorTopBar(
              isScientificExpanded = state.isScientificExpanded,
              isDarkTheme = isDarkTheme,
              hasHistory = state.history.isNotEmpty(),
              showHistoryButton = false,
              onToggleScientific = onToggleScientific,
              onToggleTheme = onToggleTheme,
              onOpenHistory = {},
            )

            CalculatorDisplay(
              formattedExpression = state.formattedExpression,
              previousExpression = state.previousExpression,
              livePreview = state.livePreview,
              errorType = state.errorType,
              justEvaluated = state.justEvaluated,
              angleMode = state.angleMode,
              showAngleBadge = state.isScientificExpanded || state.expression.contains("sin") ||
                state.expression.contains("cos") || state.expression.contains("tan"),
              onToggleAngleMode = onToggleAngleMode,
              onCopyResult = copyValueToClipboard,
              modifier = Modifier
                .weight(1f)
                .widthIn(max = 640.dp),
            )

            ScientificKeypadSection(
              visible = state.isScientificExpanded,
              angleMode = state.angleMode,
              isCompact = false,
              onToggleAngleMode = onToggleAngleMode,
              onFunction = onFunction,
              onConstant = onConstant,
              onOperator = onOperator,
              onFactorial = onFactorial,
              onNegate = onNegate,
            )

            StandardKeypad(
              isCompact = false,
              modifier = Modifier.weight(if (state.isScientificExpanded) 1.55f else 1.85f),
              onDigit = onDigit,
              onDecimal = onDecimal,
              onOperator = onOperator,
              onPercent = onPercent,
              onSmartParenthesis = onSmartParenthesis,
              onBackspace = onBackspace,
              onClear = onClear,
              onEquals = onEquals,
            )
          }

          Surface(
            modifier = Modifier
              .weight(0.85f)
              .fillMaxHeight(),
            shape = RoundedCornerShape(28.dp),
            color = LocalCalculatorColors.current.displayCard,
            border = BorderStroke(1.dp, LocalCalculatorColors.current.displayBorder),
            tonalElevation = 1.dp,
          ) {
            HistoryPanel(
              history = state.history,
              onSelectEntry = onSelectHistoryItem,
              onClearHistory = onClearHistory,
              modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp),
            )
          }
        }
      } else if (isLandscapeShort) {
        // Landscape compact height phone layout: Display & controls on left, Keypad on right
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CalculatorTopBar(
              isScientificExpanded = state.isScientificExpanded,
              isDarkTheme = isDarkTheme,
              hasHistory = state.history.isNotEmpty(),
              showHistoryButton = true,
              onToggleScientific = onToggleScientific,
              onToggleTheme = onToggleTheme,
              onOpenHistory = { showHistorySheet = true },
            )

            CalculatorDisplay(
              formattedExpression = state.formattedExpression,
              previousExpression = state.previousExpression,
              livePreview = state.livePreview,
              errorType = state.errorType,
              justEvaluated = state.justEvaluated,
              angleMode = state.angleMode,
              showAngleBadge = state.isScientificExpanded || state.expression.contains("sin") ||
                state.expression.contains("cos") || state.expression.contains("tan"),
              onToggleAngleMode = onToggleAngleMode,
              onCopyResult = copyValueToClipboard,
              compactHeight = true,
              modifier = Modifier.weight(1f),
            )

            ScientificKeypadSection(
              visible = state.isScientificExpanded,
              angleMode = state.angleMode,
              isCompact = true,
              onToggleAngleMode = onToggleAngleMode,
              onFunction = onFunction,
              onConstant = onConstant,
              onOperator = onOperator,
              onFactorial = onFactorial,
              onNegate = onNegate,
            )
          }

          StandardKeypad(
            isCompact = true,
            modifier = Modifier
              .weight(1.1f)
              .fillMaxHeight(),
            onDigit = onDigit,
            onDecimal = onDecimal,
            onOperator = onOperator,
            onPercent = onPercent,
            onSmartParenthesis = onSmartParenthesis,
            onBackspace = onBackspace,
            onClear = onClear,
            onEquals = onEquals,
          )
        }
      } else {
        // Portrait phone / medium screen layout
        Column(
          modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 560.dp)
            .align(Alignment.Center)
            .padding(horizontal = 16.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          CalculatorTopBar(
            isScientificExpanded = state.isScientificExpanded,
            isDarkTheme = isDarkTheme,
            hasHistory = state.history.isNotEmpty(),
            showHistoryButton = true,
            onToggleScientific = onToggleScientific,
            onToggleTheme = onToggleTheme,
            onOpenHistory = { showHistorySheet = true },
          )

          CalculatorDisplay(
            formattedExpression = state.formattedExpression,
            previousExpression = state.previousExpression,
            livePreview = state.livePreview,
            errorType = state.errorType,
            justEvaluated = state.justEvaluated,
            angleMode = state.angleMode,
            showAngleBadge = state.isScientificExpanded || state.expression.contains("sin") ||
              state.expression.contains("cos") || state.expression.contains("tan"),
            onToggleAngleMode = onToggleAngleMode,
            onCopyResult = copyValueToClipboard,
            modifier = Modifier.weight(if (state.isScientificExpanded) 0.9f else 1.15f),
          )

          ScientificKeypadSection(
            visible = state.isScientificExpanded,
            angleMode = state.angleMode,
            isCompact = false,
            onToggleAngleMode = onToggleAngleMode,
            onFunction = onFunction,
            onConstant = onConstant,
            onOperator = onOperator,
            onFactorial = onFactorial,
            onNegate = onNegate,
          )

          StandardKeypad(
            isCompact = false,
            modifier = Modifier.weight(if (state.isScientificExpanded) 1.75f else 2.05f),
            onDigit = onDigit,
            onDecimal = onDecimal,
            onOperator = onOperator,
            onPercent = onPercent,
            onSmartParenthesis = onSmartParenthesis,
            onBackspace = onBackspace,
            onClear = onClear,
            onEquals = onEquals,
          )
        }
      }
    }
  }

  if (showHistorySheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showHistorySheet = false },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      HistoryPanel(
        history = state.history,
        onSelectEntry = { entry, useExpression ->
          onSelectHistoryItem(entry, useExpression)
          showHistorySheet = false
        },
        onClearHistory = onClearHistory,
        onClose = { showHistorySheet = false },
      )
    }
  }
}

@Composable
private fun CalculatorTopBar(
  isScientificExpanded: Boolean,
  isDarkTheme: Boolean,
  hasHistory: Boolean,
  showHistoryButton: Boolean,
  onToggleScientific: () -> Unit,
  onToggleTheme: () -> Unit,
  onOpenHistory: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      onClick = onToggleScientific,
      shape = RoundedCornerShape(16.dp),
      color = if (isScientificExpanded) {
        MaterialTheme.colorScheme.primaryContainer
      } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
      },
      modifier = Modifier.testTag("toggle_scientific_button"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Functions,
          contentDescription = stringResource(R.string.cd_toggle_scientific),
          tint = if (isScientificExpanded) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "fx",
          style = MaterialTheme.typography.labelLarge,
          color = if (isScientificExpanded) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
        )
      }
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onToggleTheme,
        modifier = Modifier.testTag("toggle_theme_button"),
      ) {
        Icon(
          imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
          contentDescription = stringResource(R.string.cd_toggle_theme),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (showHistoryButton) {
        IconButton(
          onClick = onOpenHistory,
          modifier = Modifier.testTag("open_history_button"),
        ) {
          Box {
            Icon(
              imageVector = Icons.Outlined.History,
              contentDescription = stringResource(R.string.cd_history),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (hasHistory) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .align(Alignment.TopEnd)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ScientificKeypadSection(
  visible: Boolean,
  angleMode: AngleMode,
  isCompact: Boolean,
  onToggleAngleMode: () -> Unit,
  onFunction: (String) -> Unit,
  onConstant: (String) -> Unit,
  onOperator: (Char) -> Unit,
  onFactorial: () -> Unit,
  onNegate: () -> Unit,
) {
  AnimatedVisibility(
    visible = visible,
    enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
    exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
  ) {
    val rowHeight = if (isCompact) 42.dp else 50.dp
    val gap = if (isCompact) 6.dp else 8.dp
    val angleLabel = if (angleMode == AngleMode.DEG) {
      stringResource(R.string.mode_deg)
    } else {
      stringResource(R.string.mode_rad)
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("scientific_panel"),
      verticalArrangement = Arrangement.spacedBy(gap),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(rowHeight),
        horizontalArrangement = Arrangement.spacedBy(gap),
      ) {
        CalculatorKey(
          label = angleLabel,
          style = KeyStyle.SCIENTIFIC,
          testTag = "key_angle_mode",
          contentDescription = stringResource(R.string.cd_angle_mode),
          onClick = onToggleAngleMode,
          isCompact = true,
          fontSizeOverride = 13.sp,
          modifier = Modifier.weight(1f),
        )
        CalculatorKey(
          label = "sin",
          style = KeyStyle.SCIENTIFIC,
          testTag = "key_sin",
          onClick = { onFunction("sin(") },
          isCompact = isCompact,
          modifier = Modifier.weight(1f),
        )
        CalculatorKey(
          label = "cos",
          style = KeyStyle.SCIENTIFIC,
          testTag = "key_cos",
          onClick = { onFunction("cos(") },
          isCompact = isCompact,
          modifier = Modifier.weight(1f),
        )
        CalculatorKey(
          label = "tan",
          style = KeyStyle.SCIENTIFIC,
          testTag = "key_tan",
          onClick = { onFunction("tan(") },
          isCompact = isCompact,
          modifier = Modifier.weight(1f),
        )
        CalculatorKey(
          label = "ln",
          style = KeyStyle.SCIENTIFIC,
          testTag = "key_ln",
          onClick = { onFunction("ln(") },
          isCompact = isCompact,
          modifier = Modifier.weight(1f),
        )
        CalculatorKey(
          label = "log",
          style = KeyStyle.SCIENTIFIC,
          testTag = "key_log",
          onClick = { onFunction("log(") },
          isCompact = isCompact,
          modifier = Modifier.weight(1f),
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(rowHeight),
        horizontalArrangement = Arrangement.spacedBy(gap),
      ) {
        CalculatorKey(
          label = "±",
          style = KeyStyle.SCIENTIFIC,
          testTag = "key_negate",
          contentDescription = "Toggle sign",
          onClick = onNegate,
          isCompact = isCompact,
          modifier = Modifier.weight(1f),
        )
        CalculatorKey(
          label = "√",
          style = KeyStyle.SCIENTIFIC,
          testTag = "key_sqrt",
          contentDescription = "Square root",
          onClick = { onFunction("√(") },
          isCompact = isCompact,
          modifier = Modifier.weight(1f),
        )
        CalculatorKey(
          label = "^",
          style = KeyStyle.SCIENTIFIC,
          testTag = "key_power",
          contentDescription = "Exponent",
          onClick = { onOperator('^') },
          isCompact = isCompact,
          modifier = Modifier.weight(1f),
        )
        CalculatorKey(
          label = "π",
          style = KeyStyle.SCIENTIFIC,
          testTag = "key_pi",
          contentDescription = "Pi",
          onClick = { onConstant("π") },
          isCompact = isCompact,
          modifier = Modifier.weight(1f),
        )
        CalculatorKey(
          label = "e",
          style = KeyStyle.SCIENTIFIC,
          testTag = "key_euler",
          contentDescription = "Euler's number",
          onClick = { onConstant("e") },
          isCompact = isCompact,
          modifier = Modifier.weight(1f),
        )
        CalculatorKey(
          label = "!",
          style = KeyStyle.SCIENTIFIC,
          testTag = "key_factorial",
          contentDescription = "Factorial",
          onClick = onFactorial,
          isCompact = isCompact,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun StandardKeypad(
  isCompact: Boolean,
  modifier: Modifier = Modifier,
  onDigit: (Char) -> Unit,
  onDecimal: () -> Unit,
  onOperator: (Char) -> Unit,
  onPercent: () -> Unit,
  onSmartParenthesis: () -> Unit,
  onBackspace: () -> Unit,
  onClear: () -> Unit,
  onEquals: () -> Unit,
) {
  val gap = if (isCompact) 8.dp else 10.dp
  val cornerRadius = if (isCompact) 18.dp else 24.dp

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(gap),
  ) {
    // Row 1: AC, (), %, ÷
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
      CalculatorKey(
        label = "AC",
        style = KeyStyle.UTILITY,
        testTag = "key_clear",
        contentDescription = stringResource(R.string.cd_clear),
        onClick = onClear,
        isCompact = isCompact,
        restingCornerRadius = cornerRadius,
        modifier = Modifier.weight(1f),
      )
      CalculatorKey(
        label = "( )",
        style = KeyStyle.UTILITY,
        testTag = "key_parens",
        contentDescription = "Parentheses",
        onClick = onSmartParenthesis,
        isCompact = isCompact,
        restingCornerRadius = cornerRadius,
        modifier = Modifier.weight(1f),
      )
      CalculatorKey(
        label = "%",
        style = KeyStyle.UTILITY,
        testTag = "key_percent",
        contentDescription = "Percent",
        onClick = onPercent,
        isCompact = isCompact,
        restingCornerRadius = cornerRadius,
        modifier = Modifier.weight(1f),
      )
      CalculatorKey(
        label = "÷",
        style = KeyStyle.OPERATOR,
        testTag = "key_divide",
        contentDescription = "Divide",
        onClick = { onOperator('÷') },
        isCompact = isCompact,
        restingCornerRadius = cornerRadius,
        modifier = Modifier.weight(1f),
      )
    }

    // Row 2: 7, 8, 9, ×
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
      CalculatorKey("7", KeyStyle.DIGIT, "key_7", { onDigit('7') }, Modifier.weight(1f), isCompact = isCompact, restingCornerRadius = cornerRadius)
      CalculatorKey("8", KeyStyle.DIGIT, "key_8", { onDigit('8') }, Modifier.weight(1f), isCompact = isCompact, restingCornerRadius = cornerRadius)
      CalculatorKey("9", KeyStyle.DIGIT, "key_9", { onDigit('9') }, Modifier.weight(1f), isCompact = isCompact, restingCornerRadius = cornerRadius)
      CalculatorKey("×", KeyStyle.OPERATOR, "key_multiply", { onOperator('×') }, Modifier.weight(1f), contentDescription = "Multiply", isCompact = isCompact, restingCornerRadius = cornerRadius)
    }

    // Row 3: 4, 5, 6, −
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
      CalculatorKey("4", KeyStyle.DIGIT, "key_4", { onDigit('4') }, Modifier.weight(1f), isCompact = isCompact, restingCornerRadius = cornerRadius)
      CalculatorKey("5", KeyStyle.DIGIT, "key_5", { onDigit('5') }, Modifier.weight(1f), isCompact = isCompact, restingCornerRadius = cornerRadius)
      CalculatorKey("6", KeyStyle.DIGIT, "key_6", { onDigit('6') }, Modifier.weight(1f), isCompact = isCompact, restingCornerRadius = cornerRadius)
      CalculatorKey("−", KeyStyle.OPERATOR, "key_subtract", { onOperator('-') }, Modifier.weight(1f), contentDescription = "Subtract", isCompact = isCompact, restingCornerRadius = cornerRadius)
    }

    // Row 4: 1, 2, 3, +
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
      CalculatorKey("1", KeyStyle.DIGIT, "key_1", { onDigit('1') }, Modifier.weight(1f), isCompact = isCompact, restingCornerRadius = cornerRadius)
      CalculatorKey("2", KeyStyle.DIGIT, "key_2", { onDigit('2') }, Modifier.weight(1f), isCompact = isCompact, restingCornerRadius = cornerRadius)
      CalculatorKey("3", KeyStyle.DIGIT, "key_3", { onDigit('3') }, Modifier.weight(1f), isCompact = isCompact, restingCornerRadius = cornerRadius)
      CalculatorKey("+", KeyStyle.OPERATOR, "key_add", { onOperator('+') }, Modifier.weight(1f), contentDescription = "Add", isCompact = isCompact, restingCornerRadius = cornerRadius)
    }

    // Row 5: 0, ., ⌫, =
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
      CalculatorKey("0", KeyStyle.DIGIT, "key_0", { onDigit('0') }, Modifier.weight(1f), isCompact = isCompact, restingCornerRadius = cornerRadius)
      CalculatorKey(".", KeyStyle.DIGIT, "key_decimal", onDecimal, Modifier.weight(1f), contentDescription = "Decimal point", isCompact = isCompact, restingCornerRadius = cornerRadius)
      CalculatorKey(
        label = "⌫",
        style = KeyStyle.UTILITY,
        testTag = "key_backspace",
        contentDescription = stringResource(R.string.cd_backspace),
        icon = Icons.AutoMirrored.Outlined.Backspace,
        onClick = onBackspace,
        onLongClick = onClear,
        isCompact = isCompact,
        restingCornerRadius = cornerRadius,
        modifier = Modifier.weight(1f),
      )
      CalculatorKey("=", KeyStyle.EQUALS, "key_equals", onEquals, Modifier.weight(1f), contentDescription = "Equals", isCompact = isCompact, restingCornerRadius = cornerRadius)
    }
  }
}
