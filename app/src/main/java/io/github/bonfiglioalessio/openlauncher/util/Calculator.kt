package io.github.bonfiglioalessio.openlauncher.util

import java.math.BigDecimal
import java.math.MathContext
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

/**
 * Evaluates the arithmetic typed in Search: `+ - * / ^`, parentheses, `×` and `÷`, and `.` or
 * `,` as decimal separator. Plain numbers and anything with letters are not expressions, so
 * typing an app name or a single number never shows a result.
 */
object Calculator {
    private const val MAX_LENGTH = 120

    /** The value of [input], or null when it is not an expression with at least one operator. */
    fun evaluate(input: String): Double? {
        val expr = input.trim()
        if (expr.isEmpty() || expr.length > MAX_LENGTH || expr.none { it.isDigit() }) return null
        val normalized = expr
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace(',', '.')
        val parser = Parser(normalized)
        val value = parser.parse() ?: return null
        if (!parser.sawOperator) return null
        return value.takeIf { it.isFinite() }
    }

    /** [value] rounded to 12 significant digits, in [locale]'s number style, without grouping. */
    fun format(value: Double, locale: Locale): String {
        val rounded = BigDecimal(value).round(MathContext(12)).toDouble()
        val magnitude = abs(rounded)
        val symbols = DecimalFormatSymbols.getInstance(locale)
        val pattern = if (magnitude != 0.0 && (magnitude >= 1e15 || magnitude < 1e-9)) {
            "0.###########E0"
        } else {
            "0.###########"
        }
        val text = DecimalFormat(pattern, symbols).format(rounded)
        return if (text == "-0") "0" else text
    }

    private class Parser(private val text: String) {
        private var pos = 0
        var sawOperator = false
            private set

        fun parse(): Double? = runCatching {
            val value = expression()
            skipSpaces()
            if (pos != text.length) null else value
        }.getOrNull()

        // expression := term (('+' | '-') term)*
        private fun expression(): Double {
            var value = term()
            while (true) {
                value = when {
                    eat('+') -> value + term()
                    eat('-') -> value - term()
                    else -> return value
                }
            }
        }

        // term := unary (('*' | '/') unary)*
        private fun term(): Double {
            var value = unary()
            while (true) {
                value = when {
                    eat('*') -> value * unary()
                    eat('/') -> value / unary()
                    else -> return value
                }
            }
        }

        // unary := ('-' | '+') unary | power   (so -2^2 = -4)
        private fun unary(): Double {
            skipSpaces()
            return when {
                peek('-') -> { pos++; -unary() }
                peek('+') -> { pos++; unary() }
                else -> power()
            }
        }

        // power := primary ('^' unary)?   (right-associative)
        private fun power(): Double {
            val base = primary()
            return if (eat('^')) base.pow(unary()) else base
        }

        private fun primary(): Double {
            skipSpaces()
            if (peek('(')) {
                pos++
                val value = expression()
                require(eat(')'))
                return value
            }
            val start = pos
            while (pos < text.length && (text[pos].isDigit() || text[pos] == '.')) pos++
            require(pos > start)
            return text.substring(start, pos).toDouble()
        }

        private fun peek(ch: Char): Boolean = pos < text.length && text[pos] == ch

        /** Consumes the binary operator or parenthesis [ch] after spaces. */
        private fun eat(ch: Char): Boolean {
            skipSpaces()
            if (!peek(ch)) return false
            pos++
            if (ch != '(' && ch != ')') sawOperator = true
            return true
        }

        private fun skipSpaces() {
            while (pos < text.length && text[pos] == ' ') pos++
        }
    }
}
