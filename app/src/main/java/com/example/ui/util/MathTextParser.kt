package com.example.ui.util

sealed interface RichBlock {
    data class Heading(val text: String, val level: Int) : RichBlock
    data class Paragraph(val text: String) : RichBlock
    data class BulletItem(val text: String) : RichBlock
    data class NumberedStep(val number: String, val text: String) : RichBlock
    data class EquationBox(val expression: String) : RichBlock
    data class CodeBlock(val language: String, val code: String) : RichBlock
}

/**
 * Convertit les réponses pédagogiques (Markdown + LaTeX éventuel) en blocs natifs
 * utilisant les vrais symboles mathématiques Unicode : ×, ÷, √, π, ², ³, ≤, ≥, ≠, ≈, ∑, ∫.
 */
object MathTextParser {
    private val FRAC_REGEX = Regex("\\\\d?frac\\{([^{}]+)\\}\\{([^{}]+)\\}")
    private val SQRT_REGEX = Regex("\\\\sqrt\\{([^{}]+)\\}")
    private val NUMBERED_STEP_REGEX = Regex("^(\\d+)[.)]\\s+(.+)$")
    private val BULLET_REGEX = Regex("^[-•*]\\s+(.+)$")
    private val HEADING_REGEX = Regex("^(#{1,3})\\s+(.+)$")
    private val EQUATION_LINE_REGEX = Regex(
        "^[\\s()\\[\\]{}a-zA-Z0-9π√Δαβθλσμ∑∫×÷±≈≠≤≥²³⁴⁰¹⁵⁶⁷⁸⁹⁺⁻.,/+=\\-^]+$"
    )
    private val MATH_OPERATOR_REGEX = Regex("[=×÷√π±≈≠≤≥²³∑∫]")

    fun normalizeMathSymbols(input: String): String {
        var result = input
        // Répète pour gérer les fractions imbriquées simples
        repeat(2) {
            result = FRAC_REGEX.replace(result) { match ->
                val num = match.groupValues[1].trim()
                val den = match.groupValues[2].trim()
                val formattedNum = if (needsParens(num)) "($num)" else num
                val formattedDen = if (needsParens(den)) "($den)" else den
                "$formattedNum / $formattedDen"
            }
            result = SQRT_REGEX.replace(result) { match ->
                val inner = match.groupValues[1].trim()
                if (inner.length <= 2 && inner.all { it.isLetterOrDigit() }) "√$inner" else "√($inner)"
            }
        }

        val replacements = listOf(
            "\\times" to "×",
            "\\cdot" to "×",
            "\\div" to "÷",
            "\\pi" to "π",
            "\\sqrt" to "√",
            "\\pm" to "±",
            "\\mp" to "∓",
            "\\leq" to "≤",
            "\\le" to "≤",
            "\\geq" to "≥",
            "\\ge" to "≥",
            "\\neq" to "≠",
            "\\ne" to "≠",
            "\\approx" to "≈",
            "\\infty" to "∞",
            "\\sum" to "∑",
            "\\int" to "∫",
            "\\Delta" to "Δ",
            "\\alpha" to "α",
            "\\beta" to "β",
            "\\theta" to "θ",
            "\\lambda" to "λ",
            "\\rightarrow" to "→",
            "\\Rightarrow" to "⇒",
            "\\Leftrightarrow" to "⇔",
            "\\left" to "",
            "\\right" to "",
            "\\," to " ",
            "\\;" to " ",
            "\\quad" to "  ",
            "<=" to "≤",
            ">=" to "≥",
            "!=" to "≠",
            "=>" to "⇒",
            "->" to "→"
        )
        for ((src, dst) in replacements) {
            result = result.replace(src, dst)
        }

        // Exposants simples courants (^2, ^3, ^n, ^{...})
        result = result
            .replace("^0", "⁰")
            .replace("^1", "¹")
            .replace("^2", "²")
            .replace("^3", "³")
            .replace("^4", "⁴")
            .replace("^5", "⁵")
            .replace("^6", "⁶")
            .replace("^7", "⁷")
            .replace("^8", "⁸")
            .replace("^9", "⁹")
            .replace("^{2}", "²")
            .replace("^{3}", "³")
            .replace("^{n}", "ⁿ")

        // Supprime les délimiteurs LaTeX inline $...$
        result = result.replace(Regex("\\$([^$\\n]+)\\$")) { it.groupValues[1].trim() }
        return result
    }

    fun parse(rawText: String): List<RichBlock> {
        if (rawText.isBlank()) return emptyList()
        val lines = rawText.replace("\r\n", "\n").split("\n")
        val blocks = mutableListOf<RichBlock>()

        var i = 0
        while (i < lines.size) {
            val rawLine = lines[i]
            val trimmed = rawLine.trim()

            if (trimmed.isEmpty()) {
                i++
                continue
            }

            // Bloc de code ```
            if (trimmed.startsWith("```")) {
                val lang = trimmed.removePrefix("```").trim()
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    codeLines.add(lines[i])
                    i++
                }
                i++ // sauter la balise fermante si présente
                blocks.add(RichBlock.CodeBlock(language = lang, code = codeLines.joinToString("\n")))
                continue
            }

            // Équation multi-ligne $$ ... $$ ou \[ ... \]
            if (trimmed == "$$" || trimmed == "\\[") {
                val closing = if (trimmed == "$$") "$$" else "\\]"
                val eqLines = mutableListOf<String>()
                i++
                while (i < lines.size && lines[i].trim() != closing) {
                    val norm = normalizeMathSymbols(lines[i].trim())
                    if (norm.isNotEmpty()) eqLines.add(norm)
                    i++
                }
                i++
                if (eqLines.isNotEmpty()) {
                    blocks.add(RichBlock.EquationBox(eqLines.joinToString("\n")))
                }
                continue
            }

            // Équation sur une ligne $$...$$ ou \[...\]
            if ((trimmed.startsWith("$$") && trimmed.endsWith("$$") && trimmed.length > 4) ||
                (trimmed.startsWith("\\[") && trimmed.endsWith("\\]") && trimmed.length > 4)
            ) {
                val inner = trimmed
                    .removePrefix("$$").removeSuffix("$$")
                    .removePrefix("\\[").removeSuffix("\\]")
                    .trim()
                blocks.add(RichBlock.EquationBox(normalizeMathSymbols(inner)))
                i++
                continue
            }

            // Titre Markdown (#, ##, ###)
            HEADING_REGEX.matchEntire(trimmed)?.let { match ->
                val level = match.groupValues[1].length
                val text = normalizeMathSymbols(match.groupValues[2].trim())
                blocks.add(RichBlock.Heading(text, level))
                i++
                continue
            }

            // Étape numérotée
            NUMBERED_STEP_REGEX.matchEntire(trimmed)?.let { match ->
                blocks.add(
                    RichBlock.NumberedStep(
                        number = match.groupValues[1],
                        text = normalizeMathSymbols(match.groupValues[2].trim())
                    )
                )
                i++
                continue
            }

            // Liste à puces
            BULLET_REGEX.matchEntire(trimmed)?.let { match ->
                blocks.add(RichBlock.BulletItem(normalizeMathSymbols(match.groupValues[1].trim())))
                i++
                continue
            }

            val normalized = normalizeMathSymbols(trimmed)
            // Ligne d'équation autonome claire (ex: "x = (8 ± √16) / 4 = 3")
            if (isStandaloneEquation(normalized)) {
                blocks.add(RichBlock.EquationBox(normalized))
                i++
                continue
            }

            blocks.add(RichBlock.Paragraph(normalized))
            i++
        }

        return blocks
    }

    private fun needsParens(expr: String): Boolean {
        val trimmed = expr.trim()
        return trimmed.length > 1 && ('+' in trimmed || '-' in trimmed || ' ' in trimmed)
    }

    private fun isStandaloneEquation(line: String): Boolean {
        if (line.length < 5 || line.length > 88) return false
        if (!line.contains('=')) return false
        if (line.endsWith(':') || line.endsWith('?') || line.endsWith('.')) return false
        val wordCount = line.split(Regex("\\s+")).count { token ->
            token.length >= 4 && token.all { it.isLetter() }
        }
        if (wordCount > 1) return false
        return MATH_OPERATOR_REGEX.containsMatchIn(line) && EQUATION_LINE_REGEX.matches(line)
    }
}
