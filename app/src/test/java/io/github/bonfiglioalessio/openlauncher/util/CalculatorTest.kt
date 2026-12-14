package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class CalculatorTest {

    private fun eval(text: String) = Calculator.evaluate(text)

    @Test
    fun `evaluates operators with precedence`() {
        assertEquals(14.0, eval("2+3*4")!!, 0.0)
        assertEquals(20.0, eval("(2+3)*4")!!, 0.0)
        assertEquals(2.5, eval("10 / 4")!!, 0.0)
        assertEquals(512.0, eval("2^3^2")!!, 0.0)
        assertEquals(-4.0, eval("-2^2")!!, 0.0)
        assertEquals(-1.0, eval("2 - 3")!!, 0.0)
        assertEquals(6.0, eval("2×3")!!, 0.0)
        assertEquals(2.0, eval("6÷3")!!, 0.0)
        assertEquals(4.0, eval("2--2")!!, 0.0)
    }

    @Test
    fun `accepts comma as decimal separator`() {
        assertEquals(2.5, eval("1,5+1")!!, 1e-12)
    }

    @Test
    fun `ignores text that is not an expression`() {
        assertNull(eval(""))
        assertNull(eval("42"))
        assertNull(eval("-5"))
        assertNull(eval("(7)"))
        assertNull(eval("chrome"))
        assertNull(eval("2+x"))
        assertNull(eval("2+"))
        assertNull(eval("(2+3"))
        assertNull(eval("+39 333 1234567"))
        assertNull(eval("1/0"))
        assertNull(eval("1.2.3+1"))
    }

    @Test
    fun `formats results without float noise`() {
        assertEquals("0.3", Calculator.format(eval("0.1+0.2")!!, Locale.US))
        assertEquals("0,3", Calculator.format(eval("0.1+0.2")!!, Locale.ITALY))
        assertEquals("1000000", Calculator.format(eval("1000*1000")!!, Locale.US))
        assertEquals("0.33333333333", Calculator.format(eval("1/3")!!, Locale.US))
        assertEquals("0", Calculator.format(eval("-1*0")!!, Locale.US))
        assertEquals("1E20", Calculator.format(eval("10^20")!!, Locale.US))
    }
}
