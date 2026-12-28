/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Parser pohon ekspresi Boolean (AND/OR/NOT, frasa, wildcard) yang nerjemahin satu kueri ke sintaks siap tempel buat banyak database jurnal.
 */

enum class SearchTargetDb(val label: String, val fieldHint: String) {
    SCOPUS("Scopus", "TITLE-ABS-KEY(...)"),
    WOS("Web of Science", "TS=(...)"),
    PUBMED("PubMed", "[Title/Abstract]"),
    DIMENSIONS("Dimensions", "Full text / title_abstract"),
    OPENALEX_OQL("OpenAlex OQL", "title_and_abstract.search:..."),
    DOAJ("DOAJ v4", "title / abstract"),
    ARXIV("arXiv", "all: / ti: / abs:")
}

data class TranslatedQuery(
    val db: SearchTargetDb,
    val query: String,
    val warnings: List<String>
)

sealed interface BoolExpr {
    data class Term(val text: String, val isPhrase: Boolean, val hasWildcard: Boolean) : BoolExpr
    data class Not(val operand: BoolExpr) : BoolExpr
    data class Binary(val op: String, val left: BoolExpr, val right: BoolExpr) : BoolExpr
}

/**
 * Pure-Kotlin Boolean query parser and translator to major bibliographic database syntaxes.
 * Supports AND, OR, NOT, exact phrases ("..."), trailing wildcards (*), and nested parentheses.
 */
object BooleanSearchTranslator {

    private sealed interface Token {
        data object LParen : Token
        data object RParen : Token
        data class Op(val name: String) : Token // AND, OR, NOT
        data class Word(val text: String, val isPhrase: Boolean) : Token
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        val n = input.length
        while (i < n) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch == '(' -> { tokens.add(Token.LParen); i++ }
                ch == ')' -> { tokens.add(Token.RParen); i++ }
                ch == '"' || ch == '“' || ch == '”' -> {
                    i++
                    val start = i
                    while (i < n && input[i] != '"' && input[i] != '”') i++
                    val phrase = input.substring(start, i).trim()
                    if (phrase.isNotEmpty()) tokens.add(Token.Word(phrase, isPhrase = true))
                    if (i < n) i++
                }
                else -> {
                    val start = i
                    while (i < n && !input[i].isWhitespace() && input[i] != '(' && input[i] != ')' && input[i] != '"') {
                        i++
                    }
                    val word = input.substring(start, i).trim()
                    when (word.uppercase()) {
                        "AND", "&&" -> tokens.add(Token.Op("AND"))
                        "OR", "||" -> tokens.add(Token.Op("OR"))
                        "NOT" -> tokens.add(Token.Op("NOT"))
                        else -> if (word.isNotEmpty()) tokens.add(Token.Word(word, isPhrase = false))
                    }
                }
            }
        }
        return tokens
    }

    fun parse(raw: String): BoolExpr? {
        val tokens = tokenize(raw.trim())
        if (tokens.isEmpty()) return null
        var pos = 0

        fun peek(): Token? = tokens.getOrNull(pos)

        val holder = object {
            fun or(): BoolExpr? {
                var left = and() ?: return null
                while (peek() is Token.Op && (peek() as Token.Op).name == "OR") {
                    pos++
                    val right = and() ?: break
                    left = BoolExpr.Binary("OR", left, right)
                }
                return left
            }
            fun and(): BoolExpr? {
                var left = unary() ?: return null
                while (true) {
                    val t = peek()
                    if (t is Token.Op && t.name == "AND") {
                        pos++
                        val right = unary() ?: break
                        left = BoolExpr.Binary("AND", left, right)
                    } else if (t is Token.Word || t is Token.LParen || (t is Token.Op && t.name == "NOT")) {
                        val right = unary() ?: break
                        left = BoolExpr.Binary("AND", left, right)
                    } else break
                }
                return left
            }
            fun unary(): BoolExpr? {
                val t = peek() ?: return null
                return if (t is Token.Op && t.name == "NOT") {
                    pos++
                    val inner = unary() ?: return null
                    BoolExpr.Not(inner)
                } else primary()
            }
            fun primary(): BoolExpr? {
                val t = peek() ?: return null
                return when (t) {
                    is Token.LParen -> {
                        pos++
                        val inner = or()
                        if (peek() is Token.RParen) pos++
                        inner
                    }
                    is Token.Word -> {
                        pos++
                        BoolExpr.Term(t.text, t.isPhrase, t.text.contains('*') || t.text.contains('?'))
                    }
                    else -> {
                        pos++
                        null
                    }
                }
            }
        }
        return holder.or()
    }

    fun translateAll(rawQuery: String): List<TranslatedQuery> {
        val ast = parse(rawQuery) ?: return emptyList()
        return SearchTargetDb.entries.map { translate(ast, it) }
    }

    fun translate(ast: BoolExpr, db: SearchTargetDb): TranslatedQuery {
        val warnings = mutableSetOf<String>()

        fun emit(node: BoolExpr, isTop: Boolean = false): String = when (node) {
            is BoolExpr.Term -> {
                if (node.hasWildcard && (db == SearchTargetDb.OPENALEX_OQL || db == SearchTargetDb.ARXIV)) {
                    warnings.add("Wildcard (*) tidak didukung penuh di ${db.label}; perluas variasi kata secara manual dengan OR.")
                }
                if (node.hasWildcard && node.isPhrase && db == SearchTargetDb.PUBMED) {
                    warnings.add("PubMed menonaktifkan truncation (*) di dalam tanda kutip frasa.")
                }
                when (db) {
                    SearchTargetDb.SCOPUS -> if (node.isPhrase) "\"${node.text}\"" else node.text
                    SearchTargetDb.WOS -> if (node.isPhrase) "\"${node.text}\"" else node.text
                    SearchTargetDb.PUBMED -> {
                        val base = if (node.isPhrase) "\"${node.text}\"" else node.text
                        if (node.hasWildcard && !node.isPhrase) base else "$base[Title/Abstract]"
                    }
                    SearchTargetDb.DIMENSIONS -> if (node.isPhrase) "\"${node.text}\"" else node.text
                    SearchTargetDb.OPENALEX_OQL -> {
                        val clean = node.text.replace("*", "")
                        if (node.isPhrase) "\"$clean\"" else clean
                    }
                    SearchTargetDb.DOAJ -> {
                        val clean = if (node.isPhrase) "\"${node.text}\"" else node.text
                        "bibjson.title:$clean OR bibjson.abstract:$clean"
                    }
                    SearchTargetDb.ARXIV -> {
                        val clean = node.text.replace("*", "")
                        if (node.isPhrase) "all:\"$clean\"" else "all:$clean"
                    }
                }
            }
            is BoolExpr.Not -> {
                val inner = emit(node.operand)
                when (db) {
                    SearchTargetDb.SCOPUS -> "AND NOT ($inner)".also {
                        warnings.add("Scopus memakai AND NOT untuk mengecualikan istilah.")
                    }
                    SearchTargetDb.ARXIV -> "ANDNOT ($inner)".also {
                        warnings.add("arXiv menggunakan operator ANDNOT (tanpa spasi).")
                    }
                    SearchTargetDb.OPENALEX_OQL -> "NOT ($inner)"
                    else -> "NOT ($inner)"
                }
            }
            is BoolExpr.Binary -> {
                val l = emit(node.left)
                val r = if (node.right is BoolExpr.Not) {
                    val inner = emit(node.right.operand)
                    when (db) {
                        SearchTargetDb.SCOPUS -> return if (isTop) "$l AND NOT $inner" else "($l AND NOT $inner)"
                        SearchTargetDb.ARXIV -> return if (isTop) "$l ANDNOT $inner" else "($l ANDNOT $inner)"
                        else -> "NOT $inner"
                    }
                } else emit(node.right)
                val combined = "$l ${node.op} $r"
                if (isTop) combined else "($combined)"
            }
        }

        val body = emit(ast, isTop = true)
        val wrapped = when (db) {
            SearchTargetDb.SCOPUS -> "TITLE-ABS-KEY ( $body )"
            SearchTargetDb.WOS -> "TS=($body)"
            SearchTargetDb.PUBMED -> body
            SearchTargetDb.DIMENSIONS -> {
                warnings.add("Dimensions membatasi nested parentheses panjang; uji di filter Title and Abstract.")
                body
            }
            SearchTargetDb.OPENALEX_OQL -> "filter=title_and_abstract.search:($body)"
            SearchTargetDb.DOAJ -> {
                warnings.add("DOAJ v4 mengembalikan maks 1.000 hasil publik per kueri.")
                body
            }
            SearchTargetDb.ARXIV -> {
                warnings.add("arXiv wajib rate-limit maks 1 request per 3 detik.")
                body
            }
        }
        return TranslatedQuery(db = db, query = wrapped, warnings = warnings.toList())
    }
}
