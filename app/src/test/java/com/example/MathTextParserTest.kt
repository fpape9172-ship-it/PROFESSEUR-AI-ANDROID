package com.example

import com.example.ui.util.MathTextParser
import com.example.ui.util.RichBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MathTextParserTest {

    @Test
    fun `normalizeMathSymbols converts common LaTeX and operators to Unicode`() {
        val raw = "3 \\times 4 \\div 2 = 6, \\sqrt{16} = 4, \\pi r^2, x <= 5, y >= 2, z != 0"
        val normalized = MathTextParser.normalizeMathSymbols(raw)

        assertTrue(normalized.contains("3 × 4 ÷ 2 = 6"))
        assertTrue(normalized.contains("√(16) = 4") || normalized.contains("√16 = 4"))
        assertTrue(normalized.contains("π r²"))
        assertTrue(normalized.contains("x ≤ 5"))
        assertTrue(normalized.contains("y ≥ 2"))
        assertTrue(normalized.contains("z ≠ 0"))
    }

    @Test
    fun `normalizeMathSymbols converts fractions cleanly`() {
        val raw = "\\frac{a + b}{2} = \\frac{10}{2}"
        val normalized = MathTextParser.normalizeMathSymbols(raw)

        assertEquals("(a + b) / 2 = 10 / 2", normalized)
    }

    @Test
    fun `parse extracts heading, numbered steps, equation box, bullet, and code block`() {
        val content = """
            ## Résolution
            1. Calculer le discriminant Δ.
            $$
            \Delta = b^2 - 4 \times a \times c
            $$
            - Première racine : x₁ = 3
            ```kotlin
            val delta = b * b - 4 * a * c
            ```
        """.trimIndent()

        val blocks = MathTextParser.parse(content)
        assertEquals(5, blocks.size)
        assertTrue(blocks[0] is RichBlock.Heading)
        assertTrue(blocks[1] is RichBlock.NumberedStep)
        assertTrue(blocks[2] is RichBlock.EquationBox)
        val eq = (blocks[2] as RichBlock.EquationBox).expression
        assertTrue(eq.contains("Δ = b² - 4 × a × c"))
        assertTrue(blocks[3] is RichBlock.BulletItem)
        assertTrue(blocks[4] is RichBlock.CodeBlock)
    }

    @Test
    fun `parse detects standalone unicode equation line`() {
        val blocks = MathTextParser.parse("2x² - 8x + 6 = 0")
        assertEquals(1, blocks.size)
        assertTrue(blocks[0] is RichBlock.EquationBox)
    }

    @Test
    fun `parse blank input returns empty list`() {
        assertTrue(MathTextParser.parse("   \n\t  ").isEmpty())
    }
}
