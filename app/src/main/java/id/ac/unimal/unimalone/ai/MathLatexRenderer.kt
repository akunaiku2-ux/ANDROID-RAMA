/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.ai

/**
 * Parser dan renderer LaTeX native di Compose dari pecahan sampai delimiter tinggi — kocak juga sih bikin mini TeX engine sendiri, tapi hasilnya mulus!
 */

import androidx.compose.foundation.Canvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.example.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ac.unimal.unimalone.design.LoraFontFamily

sealed interface MathNode {
    data class Row(val children: List<MathNode>) : MathNode
    data class Text(
        val value: String,
        val italic: Boolean = false,
        val bold: Boolean = false,
        val isOperator: Boolean = false
    ) : MathNode
    data class Frac(val numerator: MathNode, val denominator: MathNode) : MathNode
    data class Sqrt(val radicand: MathNode, val index: MathNode? = null) : MathNode
    data class Script(val base: MathNode, val sub: MathNode? = null, val sup: MathNode? = null) : MathNode
    data class BigOp(val symbol: String, val lower: MathNode? = null, val upper: MathNode? = null) : MathNode
    data class Accent(val base: MathNode, val kind: String) : MathNode
    data class Delimited(val open: String, val close: String, val content: MathNode) : MathNode
    data class Matrix(val rows: List<List<MathNode>>, val open: String, val close: String) : MathNode
}

/**
 * Pure-Kotlin LaTeX AST parser and Compose vector renderer.
 * Renders display and inline math natively with zero WebView overhead.
 */
object MathLatexParser {

    val SYMBOLS: Map<String, String> = mapOf(
        // Greek lowercase
        "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ",
        "epsilon" to "ϵ", "varepsilon" to "ε", "zeta" to "ζ", "eta" to "η",
        "theta" to "θ", "vartheta" to "ϑ", "iota" to "ι", "kappa" to "κ",
        "lambda" to "λ", "mu" to "μ", "nu" to "ν", "xi" to "ξ",
        "omicron" to "ο", "pi" to "π", "varpi" to "ϖ", "rho" to "ρ",
        "varrho" to "ϱ", "sigma" to "σ", "varsigma" to "ς", "tau" to "τ",
        "upsilon" to "υ", "phi" to "ϕ", "varphi" to "φ", "chi" to "χ",
        "psi" to "ψ", "omega" to "ω",
        // Greek uppercase
        "Gamma" to "Γ", "Delta" to "Δ", "Theta" to "Θ", "Lambda" to "Λ",
        "Xi" to "Ξ", "Pi" to "Π", "Sigma" to "Σ", "Upsilon" to "Υ",
        "Phi" to "Φ", "Psi" to "Ψ", "Omega" to "Ω",
        // Operators & relations
        "pm" to "±", "mp" to "∓", "times" to "×", "div" to "÷",
        "cdot" to "·", "bullet" to "•", "ast" to "∗", "star" to "⋆",
        "circ" to "∘", "oplus" to "⊕", "otimes" to "⊗",
        "leq" to "≤", "le" to "≤", "geq" to "≥", "ge" to "≥",
        "neq" to "≠", "ne" to "≠", "approx" to "≈", "equiv" to "≡",
        "sim" to "∼", "simeq" to "≃", "cong" to "≅", "propto" to "∝",
        "ll" to "≪", "gg" to "≫", "doteq" to "≐", "perp" to "⊥",
        "parallel" to "∥", "mid" to "∣",
        // Calculus & logic & sets
        "infty" to "∞", "partial" to "∂", "nabla" to "∇",
        "forall" to "∀", "exists" to "∃", "nexists" to "∄", "neg" to "¬",
        "land" to "∧", "lor" to "∨", "in" to "∈", "notin" to "∉",
        "ni" to "∋", "subset" to "⊂", "subseteq" to "⊆", "supset" to "⊃",
        "supseteq" to "⊇", "cup" to "∪", "cap" to "∩", "setminus" to "∖",
        "emptyset" to "∅", "varnothing" to "∅",
        // Arrows
        "to" to "→", "rightarrow" to "→", "leftarrow" to "←",
        "leftrightarrow" to "↔", "Rightarrow" to "⇒", "Leftarrow" to "⇐",
        "Leftrightarrow" to "⇔", "implies" to "⇒", "iff" to "⟺",
        "mapsto" to "↦", "uparrow" to "↑", "downarrow" to "↓",
        // Dots & misc
        "ldots" to "…", "cdots" to "⋯", "vdots" to "⋮", "ddots" to "⋱",
        "dots" to "…", "angle" to "∠", "triangle" to "△", "degree" to "°",
        "prime" to "′", "ell" to "ℓ", "Re" to "ℜ", "Im" to "ℑ", "aleph" to "ℵ",
        "mathbbR" to "ℝ", "mathbbN" to "ℕ", "mathbbZ" to "ℤ", "mathbbQ" to "ℚ",
        // Spacing & escaped punctuation
        "quad" to "  ", "qquad" to "    ", "," to " ", ";" to " ", ":" to " ",
        " " to " ", "!" to "", "%" to "%", "$" to "$", "_" to "_", "{" to "{",
        "}" to "}", "&" to "&", "#" to "#", "|" to "‖"
    )

    private val BIG_OPS = mapOf(
        "sum" to "∑",
        "prod" to "∏",
        "coprod" to "∐",
        "int" to "∫",
        "iint" to "∬",
        "iiint" to "∭",
        "oint" to "∮",
        "bigcup" to "⋃",
        "bigcap" to "⋂",
        "lim" to "lim",
        "limsup" to "lim sup",
        "liminf" to "lim inf",
        "max" to "max",
        "min" to "min",
        "sup" to "sup",
        "inf" to "inf"
    )

    private val FUNCTIONS = setOf(
        "sin", "cos", "tan", "cot", "sec", "csc",
        "arcsin", "arccos", "arctan", "sinh", "cosh", "tanh",
        "log", "ln", "lg", "exp", "det", "dim", "ker", "deg",
        "arg", "mod", "bmod", "pmod", "gcd", "lcm", "Pr", "var", "Var", "Cov", "E"
    )

    private val ACCENTS = setOf("bar", "overline", "hat", "widehat", "tilde", "widetilde", "vec", "dot", "ddot")

    private val BLACKBOARD_BOLD = mapOf(
        "R" to "ℝ", "N" to "ℕ", "Z" to "ℤ", "Q" to "ℚ", "C" to "ℂ", "E" to "𝔼", "P" to "ℙ"
    )

    fun parse(raw: String): MathNode {
        val cleaned = raw
            .replace("\r\n", " ")
            .replace("\n", " ")
            .trim()
        if (cleaned.isEmpty()) return MathNode.Text("")
        val parser = Cursor(cleaned)
        return parser.parseSequence(stopAt = emptySet())
    }

    fun toUnicodeFallback(raw: String): String {
        return nodeToPlain(parse(raw)).replace(Regex("\\s{2,}"), " ").trim()
    }

    private fun nodeToPlain(node: MathNode): String = when (node) {
        is MathNode.Text -> node.value
        is MathNode.Row -> buildString {
            node.children.forEachIndexed { idx, child ->
                val isOp = child is MathNode.Text && child.isOperator
                val prevIsOp = idx > 0 && node.children[idx - 1].let { it is MathNode.Text && it.isOperator }
                val prevIsOpen = idx > 0 && node.children[idx - 1].let {
                    it is MathNode.Text && it.value in setOf("(", "[", "{")
                }
                if (isOp && idx > 0 && idx < node.children.lastIndex && !prevIsOp && !prevIsOpen) {
                    append(' ')
                    append(child.value)
                    append(' ')
                } else {
                    append(nodeToPlain(child))
                }
            }
        }
        is MathNode.Frac -> "(${nodeToPlain(node.numerator)})/(${nodeToPlain(node.denominator)})"
        is MathNode.Sqrt -> {
            val idx = node.index?.let { "^${nodeToPlain(it)}" }.orEmpty()
            "${idx}√(${nodeToPlain(node.radicand)})"
        }
        is MathNode.Script -> buildString {
            append(nodeToPlain(node.base))
            node.sub?.let { append("_${nodeToPlain(it)}") }
            node.sup?.let { append("^${nodeToPlain(it)}") }
        }
        is MathNode.BigOp -> buildString {
            append(node.symbol)
            node.lower?.let { append("_[${nodeToPlain(it)}]") }
            node.upper?.let { append("^[${nodeToPlain(it)}]") }
            append(" ")
        }
        is MathNode.Accent -> {
            val b = nodeToPlain(node.base)
            when (node.kind) {
                "bar", "overline" -> "$b\u0304"
                "hat", "widehat" -> "$b\u0302"
                "tilde", "widetilde" -> "$b\u0303"
                "vec" -> "$b\u20D7"
                "dot" -> "$b\u0307"
                "ddot" -> "$b\u0308"
                else -> b
            }
        }
        is MathNode.Delimited -> "${node.open}${nodeToPlain(node.content)}${node.close}"
        is MathNode.Matrix -> {
            val body = node.rows.joinToString("; ") { row ->
                row.joinToString(", ") { nodeToPlain(it) }
            }
            "${node.open}$body${node.close}"
        }
    }

    private class Cursor(private val s: String) {
        var pos = 0

        fun skipSpaces() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
        }

        fun peek(): Char? = if (pos < s.length) s[pos] else null

        fun parseSequence(stopAt: Set<String>): MathNode {
            val items = mutableListOf<MathNode>()
            while (pos < s.length) {
                skipSpaces()
                if (pos >= s.length) break
                val ch = s[pos]
                if (ch == '}' && "}" in stopAt) {
                    pos++
                    break
                }
                if (ch == '&' && "&" in stopAt) break
                if (ch == '\\' && s.startsWith("\\\\", pos) && "\\\\" in stopAt) break
                if (ch == '\\' && s.startsWith("\\end", pos) && "\\end" in stopAt) break
                if (ch == '\\' && s.startsWith("\\right", pos) && "\\right" in stopAt) break

                val atom = parseAtomWithScripts() ?: break
                items.add(atom)
            }
            return when (items.size) {
                0 -> MathNode.Text("")
                1 -> items[0]
                else -> MathNode.Row(items)
            }
        }

        private fun parseAtomWithScripts(): MathNode? {
            val base = parsePrimary() ?: return null
            var sub: MathNode? = null
            var sup: MathNode? = null

            while (true) {
                skipSpaces()
                val next = peek() ?: break
                if (next == '_' && sub == null) {
                    pos++
                    sub = parseScriptArg()
                } else if (next == '^' && sup == null) {
                    pos++
                    sup = parseScriptArg()
                } else {
                    break
                }
            }

            return when {
                base is MathNode.BigOp && (sub != null || sup != null) ->
                    base.copy(lower = sub, upper = sup)
                sub != null || sup != null ->
                    MathNode.Script(base = base, sub = sub, sup = sup)
                else -> base
            }
        }

        private fun parseScriptArg(): MathNode {
            skipSpaces()
            return if (peek() == '{') {
                pos++
                parseSequence(setOf("}"))
            } else {
                parsePrimary() ?: MathNode.Text("")
            }
        }

        private fun parseGroupOrPrimary(): MathNode {
            skipSpaces()
            return if (peek() == '{') {
                pos++
                parseSequence(setOf("}"))
            } else {
                parsePrimary() ?: MathNode.Text("")
            }
        }

        private fun parsePrimary(): MathNode? {
            skipSpaces()
            if (pos >= s.length) return null
            val ch = s[pos]
            return when (ch) {
                '{' -> {
                    pos++
                    parseSequence(setOf("}"))
                }
                '\\' -> parseCommand()
                '&', '}' -> null
                '+', '-', '=', '<', '>', ',', ';', ':' -> {
                    pos++
                    val glyph = if (ch == '-') "−" else ch.toString()
                    MathNode.Text(glyph, isOperator = ch in "+-=<>")
                }
                '(', ')', '[', ']', '|' -> {
                    pos++
                    MathNode.Text(ch.toString())
                }
                in '0'..'9', '.' -> {
                    val start = pos
                    while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                    MathNode.Text(s.substring(start, pos))
                }
                in 'a'..'z', in 'A'..'Z' -> {
                    pos++
                    MathNode.Text(ch.toString(), italic = true)
                }
                else -> {
                    pos++
                    MathNode.Text(ch.toString())
                }
            }
        }

        private fun parseCommand(): MathNode {
            pos++ // consume '\'
            if (pos >= s.length) return MathNode.Text("")
            val first = s[pos]
            if (!first.isLetter()) {
                pos++
                val sym = SYMBOLS[first.toString()] ?: if (first == '\\') " " else first.toString()
                return MathNode.Text(sym)
            }
            val start = pos
            while (pos < s.length && s[pos].isLetter()) pos++
            val cmd = s.substring(start, pos)

            return when (cmd) {
                "frac", "dfrac", "tfrac", "cfrac" -> {
                    val num = parseGroupOrPrimary()
                    val den = parseGroupOrPrimary()
                    MathNode.Frac(num, den)
                }
                "sqrt" -> {
                    skipSpaces()
                    val index = if (peek() == '[') {
                        pos++
                        val endBracket = s.indexOf(']', pos)
                        if (endBracket > pos) {
                            val idxStr = s.substring(pos, endBracket)
                            pos = endBracket + 1
                            parse(idxStr)
                        } else null
                    } else null
                    val radicand = parseGroupOrPrimary()
                    MathNode.Sqrt(radicand, index)
                }
                "text", "textrm", "mathrm", "operatorname" -> {
                    val txt = readRawGroup()
                    MathNode.Text(txt, italic = false, bold = false)
                }
                "mathbf", "textbf", "bm", "boldsymbol" -> {
                    val inner = parseGroupOrPrimary()
                    if (inner is MathNode.Text) inner.copy(bold = true, italic = false) else inner
                }
                "mathit", "textit" -> {
                    val inner = parseGroupOrPrimary()
                    if (inner is MathNode.Text) inner.copy(italic = true) else inner
                }
                "mathbb" -> {
                    val txt = readRawGroup().trim()
                    MathNode.Text(BLACKBOARD_BOLD[txt] ?: txt)
                }
                "left" -> {
                    val openDelim = readDelimiter()
                    val inner = parseSequence(setOf("\\right"))
                    val closeDelim = if (s.startsWith("\\right", pos)) {
                        pos += 6
                        readDelimiter()
                    } else ""
                    MathNode.Delimited(openDelim, closeDelim, inner)
                }
                "right" -> MathNode.Text("")
                "begin" -> {
                    val env = readRawGroup().trim()
                    parseEnvironment(env)
                }
                "end" -> {
                    readRawGroup()
                    MathNode.Text("")
                }
                in ACCENTS -> {
                    val base = parseGroupOrPrimary()
                    MathNode.Accent(base, cmd)
                }
                in BIG_OPS -> MathNode.BigOp(BIG_OPS[cmd] ?: cmd)
                in FUNCTIONS -> MathNode.Text(cmd, italic = false)
                "not" -> {
                    skipSpaces()
                    val next = parsePrimary()
                    val rawNext = if (next is MathNode.Text) next.value else ""
                    val negated = when (rawNext) {
                        "=" -> "≠"
                        "∈" -> "∉"
                        "⊂" -> "⊄"
                        else -> "/$rawNext"
                    }
                    MathNode.Text(negated, isOperator = true)
                }
                "limits", "nolimits", "displaystyle", "textstyle", "scriptstyle" -> MathNode.Text("")
                else -> MathNode.Text(SYMBOLS[cmd] ?: cmd, isOperator = cmd in setOf("pm", "mp", "times", "div", "cdot", "leq", "le", "geq", "ge", "neq", "ne", "approx", "equiv", "propto", "in", "notin"))
            }
        }

        private fun readRawGroup(): String {
            skipSpaces()
            if (peek() != '{') {
                return if (pos < s.length) s[pos++].toString() else ""
            }
            pos++ // '{'
            var depth = 1
            val start = pos
            while (pos < s.length && depth > 0) {
                when (s[pos]) {
                    '{' -> depth++
                    '}' -> depth--
                }
                if (depth > 0) pos++
            }
            val result = s.substring(start, pos)
            if (pos < s.length && s[pos] == '}') pos++
            return result
        }

        private fun readDelimiter(): String {
            skipSpaces()
            if (pos >= s.length) return ""
            val ch = s[pos]
            if (ch == '.') {
                pos++
                return ""
            }
            if (ch == '\\') {
                pos++
                if (pos >= s.length) return ""
                val c = s[pos]
                if (!c.isLetter()) {
                    pos++
                    return when (c) {
                        '{' -> "{"
                        '}' -> "}"
                        '|' -> "‖"
                        else -> c.toString()
                    }
                }
                val start = pos
                while (pos < s.length && s[pos].isLetter()) pos++
                return when (val cmd = s.substring(start, pos)) {
                    "langle" -> "⟨"
                    "rangle" -> "⟩"
                    "lfloor" -> "⌊"
                    "rfloor" -> "⌋"
                    "lceil" -> "⌈"
                    "rceil" -> "⌉"
                    "lbrace" -> "{"
                    "rbrace" -> "}"
                    "lvert", "rvert" -> "|"
                    "lVert", "rVert" -> "‖"
                    else -> SYMBOLS[cmd] ?: ""
                }
            }
            pos++
            return ch.toString()
        }

        private fun parseEnvironment(env: String): MathNode {
            val rows = mutableListOf<List<MathNode>>()
            var currentRow = mutableListOf<MathNode>()

            while (pos < s.length) {
                skipSpaces()
                if (s.startsWith("\\end", pos)) {
                    pos += 4
                    readRawGroup()
                    break
                }
                val cell = parseSequence(setOf("&", "\\\\", "\\end"))
                currentRow.add(cell)
                skipSpaces()
                when {
                    s.startsWith("&", pos) -> pos++
                    s.startsWith("\\\\", pos) -> {
                        pos += 2
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    s.startsWith("\\end", pos) -> {
                        pos += 4
                        readRawGroup()
                        break
                    }
                }
            }
            if (currentRow.isNotEmpty()) rows.add(currentRow)

            val (open, close) = when (env) {
                "pmatrix" -> "(" to ")"
                "bmatrix" -> "[" to "]"
                "Bmatrix" -> "{" to "}"
                "vmatrix" -> "|" to "|"
                "Vmatrix" -> "‖" to "‖"
                "cases" -> "{" to ""
                else -> "" to ""
            }
            if (rows.size == 1 && rows[0].size == 1 && open.isEmpty() && close.isEmpty()) {
                return rows[0][0]
            }
            return MathNode.Matrix(rows, open, close)
        }
    }
}

@Composable
fun MathDisplayBlock(
    latex: String,
    modifier: Modifier = Modifier
) {
    val node = remember(latex) { MathLatexParser.parse(latex) }
    val scroll = rememberScrollState()
    val textColor = MaterialTheme.colorScheme.onSurface
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val bgColor = MaterialTheme.colorScheme.surfaceContainerLow

    val formulaDescription = stringResource(
        R.string.math_formula_cd, MathLatexParser.toUnicodeFallback(latex)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(bgColor)
            .border(0.75.dp, borderColor, MaterialTheme.shapes.large)
            .clearAndSetSemantics { contentDescription = formulaDescription }
            .horizontalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        RenderMathNode(
            node = node,
            fontSize = 17.sp,
            color = textColor,
            isDisplay = true
        )
    }
}

@Composable
fun MathInlineView(
    latex: String,
    fontSize: TextUnit = 15.sp,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val node = remember(latex) { MathLatexParser.parse(latex) }
    Box(modifier = Modifier.padding(horizontal = 1.dp)) {
        RenderMathNode(
            node = node,
            fontSize = fontSize,
            color = color,
            isDisplay = false
        )
    }
}

@Composable
private fun RenderMathNode(
    node: MathNode,
    fontSize: TextUnit,
    color: Color,
    isDisplay: Boolean
) {
    val subSize = (fontSize.value * 0.72f).coerceAtLeast(9.5f).sp
    val smallFracSize = (fontSize.value * 0.88f).coerceAtLeast(11f).sp

    when (node) {
        is MathNode.Text -> {
            if (node.value.isNotEmpty()) {
                val padH = if (node.isOperator) 3.dp else 0.dp
                Text(
                    text = node.value,
                    fontFamily = LoraFontFamily,
                    fontSize = fontSize,
                    fontStyle = if (node.italic) FontStyle.Italic else FontStyle.Normal,
                    fontWeight = if (node.bold) FontWeight.Bold else FontWeight.Normal,
                    color = color,
                    modifier = if (padH > 0.dp) Modifier.padding(horizontal = padH) else Modifier
                )
            }
        }

        is MathNode.Row -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.5.dp)
            ) {
                node.children.forEach { child ->
                    RenderMathNode(child, fontSize, color, isDisplay)
                }
            }
        }

        is MathNode.Frac -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .padding(horizontal = 3.dp)
            ) {
                Box(modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)) {
                    RenderMathNode(node.numerator, smallFracSize, color, false)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.2.dp)
                        .background(color)
                )
                Box(modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)) {
                    RenderMathNode(node.denominator, smallFracSize, color, false)
                }
            }
        }

        is MathNode.Sqrt -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (node.index != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Top)
                            .padding(top = 1.dp, end = 0.dp)
                    ) {
                        RenderMathNode(node.index, (fontSize.value * 0.6f).coerceAtLeast(8.5f).sp, color, false)
                    }
                }
                Row(
                    modifier = Modifier.padding(horizontal = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Drawn radical hook
                    Canvas(
                        modifier = Modifier
                            .width(10.dp)
                            .height((fontSize.value * 1.35f).dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val path = Path().apply {
                            moveTo(0f, h * 0.62f)
                            lineTo(w * 0.28f, h * 0.56f)
                            lineTo(w * 0.58f, h * 0.96f)
                            lineTo(w, h * 0.06f)
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    Column(modifier = Modifier.width(IntrinsicSize.Max)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.2.dp)
                                .background(color)
                        )
                        Box(modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)) {
                            RenderMathNode(node.radicand, fontSize, color, false)
                        }
                    }
                }
            }
        }

        is MathNode.Script -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RenderMathNode(node.base, fontSize, color, isDisplay)
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.padding(start = 1.dp)
                ) {
                    if (node.sup != null) {
                        Box(modifier = Modifier.padding(bottom = if (node.sub != null) 0.dp else 6.dp)) {
                            RenderMathNode(node.sup, subSize, color, false)
                        }
                    }
                    if (node.sub != null) {
                        Box(modifier = Modifier.padding(top = if (node.sup != null) 0.dp else 7.dp)) {
                            RenderMathNode(node.sub, subSize, color, false)
                        }
                    }
                }
            }
        }

        is MathNode.BigOp -> {
            val isWordOp = node.symbol.length > 2 && node.symbol[0].isLetter()
            val opFontSize = if (isWordOp) fontSize else (fontSize.value * (if (isDisplay) 1.45f else 1.2f)).sp
            if (isDisplay || node.lower != null || node.upper != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 3.dp)
                ) {
                    if (node.upper != null) {
                        RenderMathNode(node.upper, subSize, color, false)
                    }
                    Text(
                        text = node.symbol,
                        fontFamily = LoraFontFamily,
                        fontSize = opFontSize,
                        color = color,
                        lineHeight = (opFontSize.value * 1.05f).sp
                    )
                    if (node.lower != null) {
                        RenderMathNode(node.lower, subSize, color, false)
                    }
                }
            } else {
                Text(
                    text = node.symbol,
                    fontFamily = LoraFontFamily,
                    fontSize = opFontSize,
                    color = color,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }

        is MathNode.Accent -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(IntrinsicSize.Max)
            ) {
                when (node.kind) {
                    "bar", "overline" -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 1.dp)
                            .height(1.1.dp)
                            .background(color)
                    )
                    "hat", "widehat" -> Canvas(
                        modifier = Modifier
                            .width(12.dp)
                            .height(5.dp)
                    ) {
                        val path = Path().apply {
                            moveTo(0f, size.height)
                            lineTo(size.width / 2f, 0f)
                            lineTo(size.width, size.height)
                        }
                        drawPath(path, color, style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    "tilde", "widetilde" -> Text(
                        text = "~",
                        fontFamily = LoraFontFamily,
                        fontSize = (fontSize.value * 0.7f).sp,
                        lineHeight = 7.sp,
                        color = color
                    )
                    "vec" -> Canvas(
                        modifier = Modifier
                            .width(13.dp)
                            .height(5.dp)
                    ) {
                        val midY = size.height / 2f
                        drawLine(color, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1.dp.toPx())
                        drawLine(color, Offset(size.width - 3.dp.toPx(), 0f), Offset(size.width, midY), strokeWidth = 1.dp.toPx())
                        drawLine(color, Offset(size.width - 3.dp.toPx(), size.height), Offset(size.width, midY), strokeWidth = 1.dp.toPx())
                    }
                    "dot" -> Text(
                        text = "·",
                        fontSize = fontSize,
                        lineHeight = 6.sp,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                    "ddot" -> Text(
                        text = "··",
                        fontSize = (fontSize.value * 0.85f).sp,
                        lineHeight = 6.sp,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                }
                RenderMathNode(node.base, fontSize, color, false)
            }
        }

        is MathNode.Delimited -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(IntrinsicSize.Min)
            ) {
                if (node.open.isNotEmpty()) {
                    TallDelimiter(node.open, color)
                }
                Box(modifier = Modifier.padding(horizontal = 2.dp)) {
                    RenderMathNode(node.content, fontSize, color, isDisplay)
                }
                if (node.close.isNotEmpty()) {
                    TallDelimiter(node.close, color)
                }
            }
        }

        is MathNode.Matrix -> {
            val colCount = node.rows.maxOfOrNull { it.size } ?: 0
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(IntrinsicSize.Min)
            ) {
                if (node.open.isNotEmpty()) {
                    TallDelimiter(node.open, color)
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    node.rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (c in 0 until colCount) {
                                val cell = row.getOrNull(c) ?: MathNode.Text("")
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.widthIn(min = 18.dp)
                                ) {
                                    RenderMathNode(cell, (fontSize.value * 0.92f).sp, color, false)
                                }
                            }
                        }
                    }
                }
                if (node.close.isNotEmpty()) {
                    TallDelimiter(node.close, color)
                }
            }
        }
    }
}

@Composable
private fun TallDelimiter(symbol: String, color: Color) {
    val drawSimpleBracket = symbol in setOf("(", ")", "[", "]", "{", "}", "|", "‖")
    if (!drawSimpleBracket) {
        Text(
            text = symbol,
            fontFamily = LoraFontFamily,
            fontSize = 19.sp,
            color = color
        )
        return
    }
    Canvas(
        modifier = Modifier
            .width(if (symbol == "|" || symbol == "‖") 6.dp else 9.dp)
            .fillMaxHeight()
            .padding(vertical = 1.dp)
    ) {
        val stroke = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        val path = Path()
        when (symbol) {
            "[" -> {
                path.moveTo(w * 0.85f, 0f)
                path.lineTo(w * 0.25f, 0f)
                path.lineTo(w * 0.25f, h)
                path.lineTo(w * 0.85f, h)
                drawPath(path, color, style = stroke)
            }
            "]" -> {
                path.moveTo(w * 0.15f, 0f)
                path.lineTo(w * 0.75f, 0f)
                path.lineTo(w * 0.75f, h)
                path.lineTo(w * 0.15f, h)
                drawPath(path, color, style = stroke)
            }
            "(" -> {
                path.moveTo(w * 0.85f, 0f)
                path.quadraticTo(0f, h / 2f, w * 0.85f, h)
                drawPath(path, color, style = stroke)
            }
            ")" -> {
                path.moveTo(w * 0.15f, 0f)
                path.quadraticTo(w, h / 2f, w * 0.15f, h)
                drawPath(path, color, style = stroke)
            }
            "{" -> {
                path.moveTo(w * 0.9f, 0f)
                path.quadraticTo(w * 0.45f, 0f, w * 0.45f, h * 0.28f)
                path.lineTo(w * 0.45f, h * 0.42f)
                path.quadraticTo(w * 0.45f, h * 0.5f, 0f, h * 0.5f)
                path.quadraticTo(w * 0.45f, h * 0.5f, w * 0.45f, h * 0.58f)
                path.lineTo(w * 0.45f, h * 0.72f)
                path.quadraticTo(w * 0.45f, h, w * 0.9f, h)
                drawPath(path, color, style = stroke)
            }
            "}" -> {
                path.moveTo(w * 0.1f, 0f)
                path.quadraticTo(w * 0.55f, 0f, w * 0.55f, h * 0.28f)
                path.lineTo(w * 0.55f, h * 0.42f)
                path.quadraticTo(w * 0.55f, h * 0.5f, w, h * 0.5f)
                path.quadraticTo(w * 0.55f, h * 0.5f, w * 0.55f, h * 0.58f)
                path.lineTo(w * 0.55f, h * 0.72f)
                path.quadraticTo(w * 0.55f, h, w * 0.1f, h)
                drawPath(path, color, style = stroke)
            }
            "|" -> {
                drawLine(color, Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 1.25.dp.toPx())
            }
            "‖" -> {
                drawLine(color, Offset(w * 0.3f, 0f), Offset(w * 0.3f, h), strokeWidth = 1.15.dp.toPx())
                drawLine(color, Offset(w * 0.7f, 0f), Offset(w * 0.7f, h), strokeWidth = 1.15.dp.toPx())
            }
        }
    }
}
