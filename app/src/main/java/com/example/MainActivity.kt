package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.calculator.AppThemeMode
import com.example.calculator.CalculatorViewModel
import com.example.ui.CalculatorScreen
import com.example.ui.theme.CalculatorTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: CalculatorViewModel = viewModel()
      val state by viewModel.uiState.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()
      val isDarkTheme = when (state.themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
      }

      LaunchedEffect(isDarkTheme) {
        enableEdgeToEdge(
          statusBarStyle = SystemBarStyle.auto(
            lightScrim = Color.TRANSPARENT,
            darkScrim = Color.TRANSPARENT,
          ) { isDarkTheme },
          navigationBarStyle = SystemBarStyle.auto(
            lightScrim = Color.TRANSPARENT,
            darkScrim = Color.TRANSPARENT,
          ) { isDarkTheme },
        )
      }

      CalculatorTheme(darkTheme = isDarkTheme) {
        CalculatorScreen(
          state = state,
          isDarkTheme = isDarkTheme,
          onDigit = viewModel::onDigit,
          onDecimal = viewModel::onDecimal,
          onOperator = viewModel::onOperator,
          onPercent = viewModel::onPercent,
          onSmartParenthesis = viewModel::onSmartParenthesis,
          onNegate = viewModel::onNegate,
          onFunction = viewModel::onFunction,
          onConstant = viewModel::onConstant,
          onFactorial = viewModel::onFactorial,
          onBackspace = viewModel::onBackspace,
          onClear = viewModel::onClear,
          onEquals = viewModel::onEquals,
          onToggleAngleMode = viewModel::onToggleAngleMode,
          onToggleScientific = viewModel::onToggleScientific,
          onToggleTheme = { viewModel.onCycleThemeMode(isDarkTheme) },
          onSelectHistoryItem = viewModel::onSelectHistoryItem,
          onClearHistory = viewModel::onClearHistory,
        )
      }
    }
  }
}
