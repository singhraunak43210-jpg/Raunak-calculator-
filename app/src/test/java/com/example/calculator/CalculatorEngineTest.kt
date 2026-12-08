package com.example.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

  @Test
  fun `basic arithmetic respects operator precedence and BigDecimal precision`() {
    val res1 = CalculatorEngine.evaluate("2+3×4")
    assertEquals(EvaluationResult.Success("14", "14"), res1)

    val res2 = CalculatorEngine.evaluate("0.1+0.2")
    assertEquals(EvaluationResult.Success("0.3", "0.3"), res2)

    val res3 = CalculatorEngine.evaluate("1000000×2")
    assertEquals(EvaluationResult.Success("2,000,000", "2000000"), res3)
  }

  @Test
  fun `parentheses and implicit multiplication work accurately`() {
    val res1 = CalculatorEngine.evaluate("2(3+4)")
    assertEquals(EvaluationResult.Success("14", "14"), res1)

    val res2 = CalculatorEngine.evaluate("(2+3)(4+5)")
    assertEquals(EvaluationResult.Success("45", "45"), res2)

    // Auto-close unclosed parens
    val res3 = CalculatorEngine.evaluate("2×(5+3")
    assertEquals(EvaluationResult.Success("16", "16"), res3)
  }

  @Test
  fun `scientific functions respect DEG and RAD modes`() {
    val sin30Deg = CalculatorEngine.evaluate("sin(30)", AngleMode.DEG)
    assertEquals(EvaluationResult.Success("0.5", "0.5"), sin30Deg)

    val cos90Deg = CalculatorEngine.evaluate("cos(90)", AngleMode.DEG)
    assertEquals(EvaluationResult.Success("0", "0"), cos90Deg)

    val sinPiRad = CalculatorEngine.evaluate("sin(π)", AngleMode.RAD)
    assertEquals(EvaluationResult.Success("0", "0"), sinPiRad)

    val sqrtVal = CalculatorEngine.evaluate("√(144)")
    assertEquals(EvaluationResult.Success("12", "12"), sqrtVal)

    val factVal = CalculatorEngine.evaluate("5!")
    assertEquals(EvaluationResult.Success("120", "120"), factVal)

    val pctVal = CalculatorEngine.evaluate("200×15%")
    assertEquals(EvaluationResult.Success("30", "30"), pctVal)
  }

  @Test
  fun `errors are reported cleanly`() {
    assertEquals(
      EvaluationResult.Error(CalcErrorType.DIVIDE_BY_ZERO),
      CalculatorEngine.evaluate("42÷0"),
    )
    assertEquals(
      EvaluationResult.Error(CalcErrorType.DOMAIN_ERROR),
      CalculatorEngine.evaluate("√(-4)"),
    )
    assertEquals(
      EvaluationResult.Error(CalcErrorType.DOMAIN_ERROR),
      CalculatorEngine.evaluate("tan(90)", AngleMode.DEG),
    )
    assertTrue(CalculatorEngine.evaluate("5+(") is EvaluationResult.Error)
  }

  @Test
  fun `viewmodel records history and supports backspace of function prefix`() {
    val vm = CalculatorViewModel()
    vm.onFunction("sin(")
    vm.onDigit('3')
    vm.onDigit('0')
    assertEquals("sin(30", vm.uiState.value.expression)
    assertEquals("0.5", vm.uiState.value.livePreview)

    vm.onEquals()
    assertEquals("0.5", vm.uiState.value.expression)
    assertEquals(1, vm.uiState.value.history.size)

    vm.onClear()
    vm.onFunction("cos(")
    vm.onBackspace()
    assertEquals("", vm.uiState.value.expression)
  }
}
