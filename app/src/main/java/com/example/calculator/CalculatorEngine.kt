package com.example.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class AngleMode {
  DEG,
  RAD,
}

enum class CalcErrorType {
  DIVIDE_BY_ZERO,
  INVALID_EXPRESSION,
  DOMAIN_ERROR,
  OVERFLOW,
}

sealed interface EvaluationResult {
  data class Success(val formatted: String, val rawValue: String) : EvaluationResult
  data class Error(val type: CalcErrorType) : EvaluationResult
  data object Incomplete : EvaluationResult
}

object CalculatorEngine {

  private val CALC_MC = MathContext(34, RoundingMode.HALF_UP)
  private val DISPLAY_MC = MathContext(12, RoundingMode.HALF_UP)
  private val MAX_SCI_THRESHOLD = BigDecimal("1e12")
  private val MIN_SCI_THRESHOLD = BigDecimal("1e-9")

  private val FUNCTION_NAMES = listOf("sin", "cos", "tan", "log", "ln", "√")

  private sealed interface Token {
    data class Number(val value: BigDecimal) : Token
    data class Constant(val symbol: Char) : Token
    data class Operator(val symbol: Char) : Token
    data class Function(val name: String) : Token
    data object LeftParen : Token
    data object RightParen : Token
    data object Percent : Token
    data object Factorial : Token
    data object UnaryMinus : Token
  }

  fun evaluate(
    expression: String,
    angleMode: AngleMode = AngleMode.DEG,
    autoCloseParens: Boolean = true,
  ): EvaluationResult {
    val trimmed = expression.trim()
    if (trimmed.isEmpty()) return EvaluationResult.Incomplete

    val normalized = if (autoCloseParens) autoBalanceParentheses(trimmed) else trimmed
    val tokens = tokenize(normalized) ?: return EvaluationResult.Error(CalcErrorType.INVALID_EXPRESSION)
    if (tokens.isEmpty()) return EvaluationResult.Incomplete

    val expandedTokens = insertImplicitMultiplication(tokens)

    return try {
      val parser = Parser(expandedTokens, angleMode)
      val result = parser.parseExpression()
      if (!parser.isAtEnd()) {
        return EvaluationResult.Error(CalcErrorType.INVALID_EXPRESSION)
      }
      val cleaned = cleanNumericNoise(result)
      val raw = toRawString(cleaned)
      val formatted = formatBigDecimal(cleaned)
      EvaluationResult.Success(formatted = formatted, rawValue = raw)
    } catch (e: DivisionByZeroException) {
      EvaluationResult.Error(CalcErrorType.DIVIDE_BY_ZERO)
    } catch (e: DomainException) {
      EvaluationResult.Error(CalcErrorType.DOMAIN_ERROR)
    } catch (e: OverflowException) {
      EvaluationResult.Error(CalcErrorType.OVERFLOW)
    } catch (e: SyntaxException) {
      EvaluationResult.Error(CalcErrorType.INVALID_EXPRESSION)
    } catch (e: ArithmeticException) {
      EvaluationResult.Error(CalcErrorType.OVERFLOW)
    }
  }

  fun evaluateLivePreview(
    expression: String,
    angleMode: AngleMode = AngleMode.DEG,
  ): EvaluationResult {
    val trimmed = expression.trim()
    if (trimmed.isEmpty()) return EvaluationResult.Incomplete

    // Don't show live preview for a bare single number or trailing decimal without operations
    val hasOperatorOrFunc =
      trimmed.any { it in charArrayOf('+', '−', '-', '×', '*', '÷', '/', '^', '%', '!', 'π', 'e', '√') } ||
        FUNCTION_NAMES.any { trimmed.contains("$it(") }

    if (!hasOperatorOrFunc) return EvaluationResult.Incomplete

    // If expression ends with a binary operator or open parenthesis, strip trailing incomplete ops for preview?
    // Better: show Incomplete when ending in binary op so it feels calm and flicker-free while typing.
    val last = trimmed.last()
    if (last in charArrayOf('+', '−', '-', '×', '*', '÷', '/', '^', '(')) {
      return EvaluationResult.Incomplete
    }

    return evaluate(trimmed, angleMode = angleMode, autoCloseParens = true)
  }

  fun formatExpressionForDisplay(expression: String): String {
    if (expression.isEmpty()) return ""
    val sb = StringBuilder()
    var i = 0
    while (i < expression.length) {
      val ch = expression[i]
      if (ch.isDigit() || ch == '.') {
        val start = i
        while (i < expression.length && (expression[i].isDigit() || expression[i] == '.')) {
          i++
        }
        val numToken = expression.substring(start, i)
        sb.append(formatNumberTokenWithCommas(numToken))
      } else {
        sb.append(ch)
        i++
      }
    }
    return sb.toString()
  }

  private fun formatNumberTokenWithCommas(token: String): String {
    if (token.isEmpty()) return token
    val dotIndex = token.indexOf('.')
    val intPart = if (dotIndex >= 0) token.substring(0, dotIndex) else token
    val decPart = if (dotIndex >= 0) token.substring(dotIndex) else ""

    if (intPart.length <= 3) return token
    val grouped = StringBuilder()
    var count = 0
    for (idx in intPart.length - 1 downTo 0) {
      grouped.append(intPart[idx])
      count++
      if (count % 3 == 0 && idx > 0) {
        grouped.append(',')
      }
    }
    return grouped.reverse().toString() + decPart
  }

  private fun autoBalanceParentheses(expr: String): String {
    var openCount = 0
    for (c in expr) {
      if (c == '(') openCount++
      else if (c == ')' && openCount > 0) openCount--
    }
    return if (openCount > 0) expr + ")".repeat(openCount) else expr
  }

  private fun tokenize(input: String): List<Token>? {
    val tokens = mutableListOf<Token>()
    var i = 0
    while (i < input.length) {
      val c = input[i]
      when {
        c.isWhitespace() -> i++
        c.isDigit() || c == '.' -> {
          val start = i
          var dotCount = 0
          while (i < input.length && (input[i].isDigit() || input[i] == '.')) {
            if (input[i] == '.') dotCount++
            if (dotCount > 1) return null
            i++
          }
          // Support scientific notation inside numbers like 1.5E10 or 1.5e-5
          if (i < input.length && (input[i] == 'E') ) {
            i++
            if (i < input.length && (input[i] == '+' || input[i] == '-' || input[i] == '−')) {
              i++
            }
            val expStart = i
            while (i < input.length && input[i].isDigit()) i++
            if (i == expStart) return null
          }
          val rawNum = input.substring(start, i).replace('−', '-')
          val bd = rawNum.toBigDecimalOrNull() ?: return null
          tokens.add(Token.Number(bd))
        }
        c == 'π' || c == 'e' -> {
          tokens.add(Token.Constant(c))
          i++
        }
        c == '(' -> {
          tokens.add(Token.LeftParen)
          i++
        }
        c == ')' -> {
          tokens.add(Token.RightParen)
          i++
        }
        c == '%' -> {
          tokens.add(Token.Percent)
          i++
        }
        c == '!' -> {
          tokens.add(Token.Factorial)
          i++
        }
        c == '+' || c == '^' -> {
          tokens.add(Token.Operator(c))
          i++
        }
        c == '×' || c == '*' -> {
          tokens.add(Token.Operator('×'))
          i++
        }
        c == '÷' || c == '/' -> {
          tokens.add(Token.Operator('÷'))
          i++
        }
        c == '-' || c == '−' -> {
          val prev = tokens.lastOrNull()
          val isUnary =
            prev == null ||
              prev is Token.Operator ||
              prev is Token.LeftParen ||
              prev is Token.UnaryMinus
          if (isUnary) {
            tokens.add(Token.UnaryMinus)
          } else {
            tokens.add(Token.Operator('-'))
          }
          i++
        }
        c == '√' -> {
          tokens.add(Token.Function("√"))
          i++
        }
        c.isLetter() -> {
          val matched = FUNCTION_NAMES.firstOrNull { fn ->
            fn != "√" && input.startsWith(fn, startIndex = i)
          } ?: return null
          tokens.add(Token.Function(matched))
          i += matched.length
        }
        else -> return null
      }
    }
    return tokens
  }

  private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
    if (tokens.size < 2) return tokens
    val result = ArrayList<Token>(tokens.size + 4)
    for (i in tokens.indices) {
      val curr = tokens[i]
      if (i > 0) {
        val prev = tokens[i - 1]
        val prevIsValue =
          prev is Token.Number ||
            prev is Token.Constant ||
            prev is Token.RightParen ||
            prev is Token.Percent ||
            prev is Token.Factorial
        val currStartsValue =
          curr is Token.Number ||
            curr is Token.Constant ||
            curr is Token.LeftParen ||
            curr is Token.Function
        if (prevIsValue && currStartsValue) {
          result.add(Token.Operator('×'))
        }
      }
      result.add(curr)
    }
    return result
  }

  private class DivisionByZeroException : RuntimeException()
  private class DomainException : RuntimeException()
  private class OverflowException : RuntimeException()
  private class SyntaxException : RuntimeException()

  private class Parser(
    private val tokens: List<Token>,
    private val angleMode: AngleMode,
  ) {
    private var pos = 0

    fun isAtEnd(): Boolean = pos >= tokens.size

    private fun peek(): Token? = tokens.getOrNull(pos)

    private fun consume(): Token {
      if (pos >= tokens.size) throw SyntaxException()
      return tokens[pos++]
    }

    fun parseExpression(): BigDecimal {
      var left = parseTerm()
      while (true) {
        val op = peek()
        if (op is Token.Operator && (op.symbol == '+' || op.symbol == '-')) {
          consume()
          val right = parseTerm()
          left = if (op.symbol == '+') {
            left.add(right, CALC_MC)
          } else {
            left.subtract(right, CALC_MC)
          }
        } else {
          break
        }
      }
      return left
    }

    private fun parseTerm(): BigDecimal {
      var left = parsePower()
      while (true) {
        val op = peek()
        if (op is Token.Operator && (op.symbol == '×' || op.symbol == '÷')) {
          consume()
          val right = parsePower()
          left = if (op.symbol == '×') {
            left.multiply(right, CALC_MC)
          } else {
            if (right.compareTo(BigDecimal.ZERO) == 0) {
              throw DivisionByZeroException()
            }
            left.divide(right, CALC_MC)
          }
        } else {
          break
        }
      }
      return left
    }

    // Power is right-associative, and unary minus binds looser than power: -2^2 = -(2^2) = -4
    private fun parsePower(): BigDecimal {
      if (peek() is Token.UnaryMinus) {
        consume()
        return parsePower().negate(CALC_MC)
      }
      val base = parsePostfix()
      val op = peek()
      if (op is Token.Operator && op.symbol == '^') {
        consume()
        val exponent = parsePower()
        return computePower(base, exponent)
      }
      return base
    }

    private fun parsePostfix(): BigDecimal {
      var value = parsePrimary()
      while (true) {
        when (peek()) {
          is Token.Percent -> {
            consume()
            value = value.divide(BigDecimal(100), CALC_MC)
          }
          is Token.Factorial -> {
            consume()
            value = computeFactorial(value)
          }
          else -> break
        }
      }
      return value
    }

    private fun parsePrimary(): BigDecimal {
      return when (val token = peek()) {
        is Token.Number -> {
          consume()
          token.value
        }
        is Token.Constant -> {
          consume()
          if (token.symbol == 'π') BigDecimal(PI, CALC_MC)
          else BigDecimal(Math.E, CALC_MC)
        }
        is Token.LeftParen -> {
          consume()
          if (peek() is Token.RightParen) throw SyntaxException()
          val inner = parseExpression()
          if (peek() !is Token.RightParen) throw SyntaxException()
          consume()
          inner
        }
        is Token.Function -> {
          consume()
          val arg = if (peek() is Token.LeftParen) {
            consume()
            if (peek() is Token.RightParen) throw SyntaxException()
            val inner = parseExpression()
            if (peek() !is Token.RightParen) throw SyntaxException()
            consume()
            inner
          } else {
            // Allow √9 without parens
            parsePostfix()
          }
          applyFunction(token.name, arg)
        }
        else -> throw SyntaxException()
      }
    }

    private fun applyFunction(name: String, arg: BigDecimal): BigDecimal {
      val d = arg.toDouble()
      if (d.isNaN() || d.isInfinite()) throw OverflowException()
      val angleRad = if (angleMode == AngleMode.DEG) Math.toRadians(d) else d

      val resultDouble = when (name) {
        "sin" -> {
          val v = sin(angleRad)
          if (abs(v) < 1e-12) 0.0 else v
        }
        "cos" -> {
          val v = cos(angleRad)
          if (abs(v) < 1e-12) 0.0 else v
        }
        "tan" -> {
          val c = cos(angleRad)
          if (abs(c) < 1e-12) throw DomainException()
          val v = tan(angleRad)
          if (abs(v) < 1e-12) 0.0 else v
        }
        "ln" -> {
          if (d <= 0.0) throw DomainException()
          ln(d)
        }
        "log" -> {
          if (d <= 0.0) throw DomainException()
          log10(d)
        }
        "√" -> {
          if (d < 0.0) throw DomainException()
          sqrt(d)
        }
        else -> throw SyntaxException()
      }

      if (resultDouble.isNaN()) throw DomainException()
      if (resultDouble.isInfinite()) throw OverflowException()
      return BigDecimal(resultDouble, DISPLAY_MC)
    }

    private fun computePower(base: BigDecimal, exponent: BigDecimal): BigDecimal {
      // Exact integer power when exponent is a small integer
      val strippedExp = exponent.stripTrailingZeros()
      if (strippedExp.scale() <= 0) {
        val expInt = try {
          strippedExp.intValueExact()
        } catch (_: ArithmeticException) {
          null
        }
        if (expInt != null && expInt in -999..999) {
          if (base.compareTo(BigDecimal.ZERO) == 0 && expInt < 0) {
            throw DivisionByZeroException()
          }
          return base.pow(expInt, CALC_MC)
        }
      }

      val b = base.toDouble()
      val e = exponent.toDouble()
      if (b == 0.0 && e < 0.0) throw DivisionByZeroException()
      if (b < 0.0 && e % 1.0 != 0.0) throw DomainException()
      val res = b.pow(e)
      if (res.isNaN()) throw DomainException()
      if (res.isInfinite()) throw OverflowException()
      return BigDecimal(res, DISPLAY_MC)
    }

    private fun computeFactorial(value: BigDecimal): BigDecimal {
      val stripped = value.stripTrailingZeros()
      if (stripped.scale() > 0 || stripped.signum() < 0) {
        throw DomainException()
      }
      val n = try {
        stripped.intValueExact()
      } catch (_: ArithmeticException) {
        throw OverflowException()
      }
      if (n > 170) throw OverflowException()
      var acc = BigDecimal.ONE
      for (k in 2..n) {
        acc = acc.multiply(BigDecimal(k), CALC_MC)
      }
      return acc
    }
  }

  private fun cleanNumericNoise(bd: BigDecimal): BigDecimal {
    if (bd.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
    val rounded = bd.round(DISPLAY_MC)
    val stripped = rounded.stripTrailingZeros()
    return if (stripped.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else stripped
  }

  private fun toRawString(bd: BigDecimal): String {
    if (bd.compareTo(BigDecimal.ZERO) == 0) return "0"
    val absVal = bd.abs()
    return if (absVal >= MAX_SCI_THRESHOLD || absVal < MIN_SCI_THRESHOLD) {
      val df = DecimalFormat("0.########E0", DecimalFormatSymbols(Locale.US))
      df.format(bd)
    } else {
      bd.toPlainString()
    }
  }

  private fun formatBigDecimal(bd: BigDecimal): String {
    if (bd.compareTo(BigDecimal.ZERO) == 0) return "0"
    val absVal = bd.abs()
    return if (absVal >= MAX_SCI_THRESHOLD || absVal < MIN_SCI_THRESHOLD) {
      val df = DecimalFormat("0.########E0", DecimalFormatSymbols(Locale.US))
      df.format(bd)
    } else {
      val plain = bd.toPlainString()
      val negative = plain.startsWith("-")
      val unsigned = if (negative) plain.substring(1) else plain
      val formatted = formatNumberTokenWithCommas(unsigned)
      if (negative) "-$formatted" else formatted
    }
  }
}
