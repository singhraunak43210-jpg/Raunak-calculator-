package com.example.calculator

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class HistoryEntry(
  val id: String = UUID.randomUUID().toString(),
  val expression: String,
  val formattedExpression: String,
  val result: String,
  val rawResult: String,
)

enum class AppThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

data class CalculatorUiState(
  val expression: String = "",
  val previousExpression: String = "",
  val livePreview: String = "",
  val errorType: CalcErrorType? = null,
  val justEvaluated: Boolean = false,
  val angleMode: AngleMode = AngleMode.DEG,
  val isScientificExpanded: Boolean = false,
  val history: List<HistoryEntry> = emptyList(),
  val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
) {
  val formattedExpression: String
    get() = CalculatorEngine.formatExpressionForDisplay(expression)
}

class CalculatorViewModel : ViewModel() {

  private val _uiState = MutableStateFlow(CalculatorUiState())
  val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

  private val binaryOperators = setOf('+', '-', '×', '÷', '^')
  private val functionPrefixes = listOf("sin(", "cos(", "tan(", "log(", "ln(", "√(")

  fun onDigit(digit: Char) {
    _uiState.update { state ->
      val base = if (state.justEvaluated || state.errorType != null) "" else state.expression
      val next = appendDigit(base, digit)
      updateWithExpression(
        state = state,
        newExpression = next,
        previousExpression = if (state.justEvaluated) "" else state.previousExpression,
        justEvaluated = false,
      )
    }
  }

  fun onDecimal() {
    _uiState.update { state ->
      val base = if (state.justEvaluated || state.errorType != null) "" else state.expression
      val lastToken = extractTrailingNumberToken(base)
      if (lastToken.contains('.')) return@update state

      val prefix = when {
        base.isEmpty() -> "0."
        base.last() in binaryOperators || base.last() == '(' -> "0."
        base.last() == ')' || base.last() == 'π' || base.last() == 'e' || base.last() == '%' || base.last() == '!' -> "×0."
        else -> "."
      }
      updateWithExpression(
        state = state,
        newExpression = base + prefix,
        previousExpression = if (state.justEvaluated) "" else state.previousExpression,
        justEvaluated = false,
      )
    }
  }

  fun onOperator(op: Char) {
    _uiState.update { state ->
      if (state.errorType != null) return@update state
      val base = state.expression
      if (base.isEmpty()) {
        return@update if (op == '-') {
          updateWithExpression(state, "-", "", justEvaluated = false)
        } else {
          state
        }
      }

      val last = base.last()
      val next = when {
        last == '(' -> {
          if (op == '-') "$base-" else base
        }
        last in binaryOperators -> {
          if (op == '-' && last != '-' && (last == '×' || last == '÷' || last == '^')) {
            "$base-"
          } else {
            // Replace trailing operator(s) if user taps another operator
            val stripped = base.dropLastWhile { it in binaryOperators }
            if (stripped.isEmpty()) {
              if (op == '-') "-" else ""
            } else {
              "$stripped$op"
            }
          }
        }
        last == '.' -> "${base}0$op"
        else -> "$base$op"
      }

      updateWithExpression(
        state = state,
        newExpression = next,
        previousExpression = if (state.justEvaluated) "" else state.previousExpression,
        justEvaluated = false,
      )
    }
  }

  fun onPercent() {
    _uiState.update { state ->
      if (state.errorType != null) return@update state
      val base = state.expression
      if (base.isEmpty()) return@update state
      val last = base.last()
      if (last in binaryOperators || last == '(' || last == '.') return@update state
      if (last == '%') return@update state

      updateWithExpression(
        state = state,
        newExpression = "$base%",
        previousExpression = if (state.justEvaluated) "" else state.previousExpression,
        justEvaluated = false,
      )
    }
  }

  fun onSmartParenthesis() {
    _uiState.update { state ->
      val base = if (state.justEvaluated || state.errorType != null) "" else state.expression
      var openCount = 0
      for (c in base) {
        if (c == '(') openCount++
        else if (c == ')' && openCount > 0) openCount--
      }

      val last = base.lastOrNull()
      val canClose =
        openCount > 0 &&
          last != null &&
          (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '%' || last == '!')

      val toAppend = if (canClose) ")" else "("
      updateWithExpression(
        state = state,
        newExpression = base + toAppend,
        previousExpression = if (state.justEvaluated) "" else state.previousExpression,
        justEvaluated = false,
      )
    }
  }

  fun onNegate() {
    _uiState.update { state ->
      if (state.errorType != null) return@update state
      val base = state.expression
      if (base.isEmpty()) {
        return@update updateWithExpression(state, "(-", "", justEvaluated = false)
      }

      // If trailing (-number, unwrap it
      val negPattern = Regex("""\(-([0-9.πe]+)$""")
      val negMatch = negPattern.find(base)
      val next = if (negMatch != null) {
        base.removeRange(negMatch.range) + negMatch.groupValues[1]
      } else {
        val numMatch = Regex("""([0-9.]+|π|e)$""").find(base)
        if (numMatch != null) {
          val num = numMatch.groupValues[1]
          val start = numMatch.range.first
          if (start == 0) {
            "-$num"
          } else if (start == 1 && base[0] == '-') {
            num
          } else {
            base.substring(0, start) + "(-$num"
          }
        } else if (base.endsWith("(-")) {
          base.dropLast(2)
        } else if (base.last() in binaryOperators || base.last() == '(') {
          "$base(-"
        } else {
          base
        }
      }

      updateWithExpression(
        state = state,
        newExpression = next,
        previousExpression = if (state.justEvaluated) "" else state.previousExpression,
        justEvaluated = false,
      )
    }
  }

  fun onFunction(funcPrefix: String) {
    _uiState.update { state ->
      val base = if (state.justEvaluated || state.errorType != null) "" else state.expression
      updateWithExpression(
        state = state,
        newExpression = base + funcPrefix,
        previousExpression = if (state.justEvaluated) "" else state.previousExpression,
        justEvaluated = false,
      )
    }
  }

  fun onConstant(constant: String) {
    _uiState.update { state ->
      val base = if (state.justEvaluated || state.errorType != null) "" else state.expression
      updateWithExpression(
        state = state,
        newExpression = base + constant,
        previousExpression = if (state.justEvaluated) "" else state.previousExpression,
        justEvaluated = false,
      )
    }
  }

  fun onFactorial() {
    _uiState.update { state ->
      if (state.errorType != null) return@update state
      val base = state.expression
      if (base.isEmpty()) return@update state
      val last = base.last()
      if (!last.isDigit() && last != ')' && last != 'π' && last != 'e') return@update state

      updateWithExpression(
        state = state,
        newExpression = "$base!",
        previousExpression = if (state.justEvaluated) "" else state.previousExpression,
        justEvaluated = false,
      )
    }
  }

  fun onBackspace() {
    _uiState.update { state ->
      if (state.errorType != null) {
        return@update updateWithExpression(state, "", "", justEvaluated = false)
      }
      val base = state.expression
      if (base.isEmpty()) return@update state

      val matchedFunc = functionPrefixes.firstOrNull { base.endsWith(it) }
      val next = if (matchedFunc != null) {
        base.dropLast(matchedFunc.length)
      } else {
        base.dropLast(1)
      }

      updateWithExpression(
        state = state,
        newExpression = next,
        previousExpression = if (state.justEvaluated) "" else state.previousExpression,
        justEvaluated = false,
      )
    }
  }

  fun onClear() {
    _uiState.update { state ->
      state.copy(
        expression = "",
        previousExpression = "",
        livePreview = "",
        errorType = null,
        justEvaluated = false,
      )
    }
  }

  fun onEquals() {
    _uiState.update { state ->
      val expr = state.expression.trim()
      if (expr.isEmpty() || state.justEvaluated) return@update state

      when (val result = CalculatorEngine.evaluate(expr, angleMode = state.angleMode, autoCloseParens = true)) {
        is EvaluationResult.Success -> {
          val formattedExpr = CalculatorEngine.formatExpressionForDisplay(expr)
          val entry = HistoryEntry(
            expression = expr,
            formattedExpression = formattedExpr,
            result = result.formatted,
            rawResult = result.rawValue,
          )
          val shouldRecord =
            formattedExpr != result.formatted &&
              (state.history.firstOrNull()?.let { it.expression == expr && it.result == result.formatted } != true)

          val updatedHistory = if (shouldRecord) {
            listOf(entry) + state.history.take(49)
          } else {
            state.history
          }

          state.copy(
            expression = result.rawValue,
            previousExpression = "$formattedExpr =",
            livePreview = "",
            errorType = null,
            justEvaluated = true,
            history = updatedHistory,
          )
        }
        is EvaluationResult.Error -> {
          state.copy(
            errorType = result.type,
            livePreview = "",
            justEvaluated = false,
          )
        }
        EvaluationResult.Incomplete -> state
      }
    }
  }

  fun onToggleAngleMode() {
    _uiState.update { state ->
      val newMode = if (state.angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
      val nextState = state.copy(angleMode = newMode)
      if (state.expression.isNotEmpty() && !state.justEvaluated) {
        updateWithExpression(nextState, state.expression, state.previousExpression, justEvaluated = false)
      } else {
        nextState
      }
    }
  }

  fun onToggleScientific() {
    _uiState.update { it.copy(isScientificExpanded = !it.isScientificExpanded) }
  }

  fun onCycleThemeMode(isCurrentlyDark: Boolean) {
    _uiState.update { state ->
      val next = when (state.themeMode) {
        AppThemeMode.SYSTEM -> if (isCurrentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK
        AppThemeMode.LIGHT -> AppThemeMode.DARK
        AppThemeMode.DARK -> AppThemeMode.LIGHT
      }
      state.copy(themeMode = next)
    }
  }

  fun onSelectHistoryItem(entry: HistoryEntry, useExpression: Boolean) {
    _uiState.update { state ->
      val target = if (useExpression) entry.expression else entry.rawResult
      updateWithExpression(
        state = state,
        newExpression = target,
        previousExpression = if (!useExpression) "${entry.formattedExpression} =" else "",
        justEvaluated = !useExpression,
      )
    }
  }

  fun onClearHistory() {
    _uiState.update { it.copy(history = emptyList()) }
  }

  private fun appendDigit(base: String, digit: Char): String {
    if (base.isEmpty()) return digit.toString()
    val token = extractTrailingNumberToken(base)
    // Prevent leading redundant zeros like 00 -> 0, or 05 -> 5
    return if (token == "0" && digit == '0') {
      base
    } else if (token == "0" && digit != '0') {
      base.dropLast(1) + digit
    } else {
      base + digit
    }
  }

  private fun extractTrailingNumberToken(expr: String): String {
    var i = expr.length - 1
    while (i >= 0 && (expr[i].isDigit() || expr[i] == '.')) {
      i--
    }
    return expr.substring(i + 1)
  }

  private fun updateWithExpression(
    state: CalculatorUiState,
    newExpression: String,
    previousExpression: String,
    justEvaluated: Boolean,
  ): CalculatorUiState {
    val preview = if (!justEvaluated && newExpression.isNotEmpty()) {
      when (val eval = CalculatorEngine.evaluateLivePreview(newExpression, state.angleMode)) {
        is EvaluationResult.Success -> eval.formatted
        else -> ""
      }
    } else {
      ""
    }
    return state.copy(
      expression = newExpression,
      previousExpression = previousExpression,
      livePreview = preview,
      errorType = null,
      justEvaluated = justEvaluated,
    )
  }
}
