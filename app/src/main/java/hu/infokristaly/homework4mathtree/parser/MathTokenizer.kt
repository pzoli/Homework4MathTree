package hu.infokristaly.homework4mathtree.parser

/**
 * Matematikai és logikai kifejezések lexikális elemzéséért (tokenizálás) felelős osztály.
 * Támogatja a számokat, szöveges konstansokat, változóneveket, műveleti jeleket, zárójeleket és relációs operátorokat.
 */
object MathTokenizer {

    fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        val len = input.length

        while (i < len) {
            val c = input[i]
            when {
                c.isWhitespace() -> {
                    i++
                }
                c == '"' || c == '\'' -> {
                    val quote = c
                    i++
                    val sb = StringBuilder()
                    while (i < len && input[i] != quote) {
                        if (input[i] == '\\' && i + 1 < len) {
                            i++
                            sb.append(input[i])
                        } else {
                            sb.append(input[i])
                        }
                        i++
                    }
                    if (i < len && input[i] == quote) {
                        i++
                    }
                    tokens.add(Token.StringLiteral(sb.toString()))
                }
                c == '+' -> {
                    tokens.add(Token.Plus)
                    i++
                }
                c == '-' -> {
                    tokens.add(Token.Minus)
                    i++
                }
                c == '*' -> {
                    tokens.add(Token.Multiply)
                    i++
                }
                c == '/' -> {
                    tokens.add(Token.Divide)
                    i++
                }
                c == '^' -> {
                    tokens.add(Token.Power)
                    i++
                }
                c == '=' && i + 1 < len && input[i + 1] == '=' -> {
                    tokens.add(Token.Equal)
                    i += 2
                }
                c == '!' && i + 1 < len && input[i + 1] == '=' -> {
                    tokens.add(Token.NotEqual)
                    i += 2
                }
                c == '<' && i + 1 < len && input[i + 1] == '=' -> {
                    tokens.add(Token.LessOrEqual)
                    i += 2
                }
                c == '>' && i + 1 < len && input[i + 1] == '=' -> {
                    tokens.add(Token.GreaterOrEqual)
                    i += 2
                }
                c == '<' -> {
                    tokens.add(Token.LessThan)
                    i++
                }
                c == '>' -> {
                    tokens.add(Token.GreaterThan)
                    i++
                }
                c == '&' && i + 1 < len && input[i + 1] == '&' -> {
                    tokens.add(Token.And)
                    i += 2
                }
                c == '|' && i + 1 < len && input[i + 1] == '|' -> {
                    tokens.add(Token.Or)
                    i += 2
                }
                c == '!' -> {
                    tokens.add(Token.Not)
                    i++
                }
                c == '√' -> {
                    tokens.add(Token.Root)
                    i++
                }
                c == 'π' -> {
                    tokens.add(Token.Variable("π"))
                    i++
                }
                c == '(' -> {
                    tokens.add(Token.LParen)
                    i++
                }
                c == ')' -> {
                    tokens.add(Token.RParen)
                    i++
                }
                c == ',' -> {
                    tokens.add(Token.Comma)
                    i++
                }
                c == '[' -> {
                    tokens.add(Token.LBracket)
                    i++
                }
                c == ']' -> {
                    tokens.add(Token.RBracket)
                    i++
                }
                c == '.' && (i + 1 >= len || !input[i + 1].isDigit()) -> {
                    tokens.add(Token.Dot)
                    i++
                }
                c.isDigit() -> {
                    val start = i
                    var hasDot = false
                    i++
                    while (i < len) {
                        val ch = input[i]
                        if (ch.isDigit()) {
                            i++
                        } else if (ch == '.' && !hasDot) {
                            hasDot = true
                            i++
                        } else {
                            break
                        }
                    }
                    val numStr = input.substring(start, i)
                    val value = numStr.toDoubleOrNull()
                        ?: throw IllegalArgumentException("Érvénytelen szám: $numStr")
                    tokens.add(Token.Number(value))
                }
                c.isLetter() || c == '_' -> {
                    val start = i
                    i++
                    while (i < len && (input[i].isLetterOrDigit() || input[i] == '_' || input[i] == '.')) {
                        i++
                    }
                    val name = input.substring(start, i)
                    when (name.lowercase()) {
                        "sqrt", "root", "gyok", "gyök" -> tokens.add(Token.Root)
                        "and" -> tokens.add(Token.And)
                        "or" -> tokens.add(Token.Or)
                        "not" -> tokens.add(Token.Not)
                        "contains" -> tokens.add(Token.Contains)
                        else -> tokens.add(Token.Variable(name))
                    }
                }
                else -> {
                    throw IllegalArgumentException("Ismeretlen karakter: '$c'")
                }
            }
        }
        return tokens
    }
}
