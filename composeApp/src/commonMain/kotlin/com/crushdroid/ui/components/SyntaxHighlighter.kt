package com.crushdroid.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.crushdroid.ui.theme.CrushPalette

/**
 * Lightweight, zero-dependency, single-pass syntax highlighter tuned for
 * CrushPalette across all 10 themes (dark & light).
 */
object SyntaxHighlighter {

    fun languageFromFilePath(path: String?): String {
        if (path.isNullOrBlank()) return ""
        val fileName = path.substringAfterLast('/').substringAfterLast('\\')
        val lowerName = fileName.lowercase()
        when (lowerName) {
            "dockerfile" -> return "dockerfile"
            "makefile", "gnumakefile" -> return "bash"
            "cmakelists.txt" -> return "cmake"
            ".gitignore", ".env", ".env.local" -> return "bash"
        }
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "kt", "kts" -> "kotlin"
            "go" -> "go"
            "java" -> "java"
            "ts", "mts", "cts" -> "typescript"
            "tsx" -> "tsx"
            "js", "mjs", "cjs" -> "javascript"
            "jsx" -> "jsx"
            "py", "pyi" -> "python"
            "rs" -> "rust"
            "c", "h" -> "c"
            "cc", "cpp", "cxx", "hpp", "hh" -> "cpp"
            "cs" -> "csharp"
            "swift" -> "swift"
            "rb" -> "ruby"
            "php" -> "php"
            "sh", "bash", "zsh", "fish" -> "bash"
            "ps1", "psm1", "psd1" -> "powershell"
            "bat", "cmd" -> "bash"
            "json", "jsonc", "jsonl" -> "json"
            "yaml", "yml" -> "yaml"
            "toml" -> "toml"
            "xml", "svg", "plist", "gradle" -> if (ext == "gradle") "groovy" else "xml"
            "html", "htm" -> "html"
            "css", "scss", "less" -> "css"
            "sql" -> "sql"
            "md", "markdown" -> "markdown"
            "diff", "patch" -> "diff"
            "properties", "ini", "cfg", "conf" -> "ini"
            else -> ext
        }
    }

    fun normalizeLanguage(raw: String): String {
        return when (raw.trim().lowercase()) {
            "kt", "kts", "kotlin" -> "kotlin"
            "go", "golang" -> "go"
            "java" -> "java"
            "ts", "tsx", "typescript" -> "typescript"
            "js", "jsx", "javascript" -> "javascript"
            "py", "python" -> "python"
            "rs", "rust" -> "rust"
            "c", "cpp", "c++", "h", "hpp", "cc", "cxx" -> "cpp"
            "cs", "csharp", "c#" -> "csharp"
            "swift" -> "swift"
            "rb", "ruby" -> "ruby"
            "sh", "bash", "zsh", "shell", "console", "ps1", "powershell", "pwsh" -> "bash"
            "json", "jsonc" -> "json"
            "yaml", "yml" -> "yaml"
            "toml", "ini", "properties", "conf" -> "toml"
            "xml", "html", "htm", "svg" -> "xml"
            "css", "scss", "less" -> "css"
            "sql" -> "sql"
            "diff", "patch" -> "diff"
            "groovy", "gradle" -> "groovy"
            "dockerfile", "docker" -> "bash"
            else -> ""
        }
    }

    fun highlight(code: String, language: String, palette: CrushPalette): AnnotatedString {
        val lang = normalizeLanguage(language)
        if (lang.isEmpty() || code.isEmpty()) {
            return AnnotatedString(code)
        }
        // Cap highlighting for massive blobs to keep frame times crisp on mobile
        if (code.length > 24_000) {
            return AnnotatedString(code)
        }
        return when (lang) {
            "json" -> highlightJson(code, palette)
            "yaml" -> highlightYaml(code, palette)
            "toml" -> highlightToml(code, palette)
            "xml" -> highlightXml(code, palette)
            "diff" -> highlightDiff(code, palette)
            "bash" -> highlightBash(code, palette)
            else -> highlightCLikeOrScript(code, lang, palette)
        }
    }

    private fun highlightJson(code: String, palette: CrushPalette): AnnotatedString = buildAnnotatedString {
        append(code)
        val keyStyle = SpanStyle(color = palette.accent)
        val strStyle = SpanStyle(color = palette.success)
        val numStyle = SpanStyle(color = palette.attention)
        val kwStyle = SpanStyle(color = palette.keyword, fontWeight = FontWeight.Medium)

        var i = 0
        val n = code.length
        while (i < n) {
            when (val ch = code[i]) {
                '"' -> {
                    val end = scanQuoted(code, i, '"')
                    var j = end
                    while (j < n && (code[j] == ' ' || code[j] == '\t')) j++
                    val isKey = j < n && code[j] == ':'
                    addStyle(if (isKey) keyStyle else strStyle, i, end)
                    i = end
                }
                '-', in '0'..'9' -> {
                    val end = scanNumber(code, i)
                    addStyle(numStyle, i, end)
                    i = end
                }
                't', 'f', 'n' -> {
                    val end = scanIdent(code, i)
                    val word = code.substring(i, end)
                    if (word == "true" || word == "false" || word == "null") {
                        addStyle(kwStyle, i, end)
                    }
                    i = end
                }
                else -> i++
            }
        }
    }

    private fun highlightYaml(code: String, palette: CrushPalette): AnnotatedString = buildAnnotatedString {
        append(code)
        val commentStyle = SpanStyle(color = palette.fgMostSubtle, fontStyle = FontStyle.Italic)
        val keyStyle = SpanStyle(color = palette.accent)
        val strStyle = SpanStyle(color = palette.success)
        val numStyle = SpanStyle(color = palette.attention)
        val kwStyle = SpanStyle(color = palette.keyword, fontWeight = FontWeight.Medium)

        var lineStart = 0
        val n = code.length
        while (lineStart < n) {
            val nl = code.indexOf('\n', lineStart)
            val lineEnd = if (nl < 0) n else nl
            var i = lineStart
            while (i < lineEnd && (code[i] == ' ' || code[i] == '\t')) i++
            if (i < lineEnd && code[i] == '#') {
                addStyle(commentStyle, i, lineEnd)
            } else {
                if (i < lineEnd && code[i] == '-' && (i + 1 >= lineEnd || code[i + 1] == ' ')) {
                    addStyle(kwStyle, i, i + 1)
                    i++
                    while (i < lineEnd && code[i] == ' ') i++
                }
                val colon = findYamlColon(code, i, lineEnd)
                if (colon > i) {
                    addStyle(keyStyle, i, colon)
                    i = colon + 1
                }
                while (i < lineEnd) {
                    when (val ch = code[i]) {
                        '#' -> {
                            if (i == lineStart || code[i - 1] == ' ' || code[i - 1] == '\t') {
                                addStyle(commentStyle, i, lineEnd)
                                break
                            }
                            i++
                        }
                        '"', '\'' -> {
                            val end = scanQuoted(code, i, ch).coerceAtMost(lineEnd)
                            addStyle(strStyle, i, end)
                            i = end
                        }
                        in '0'..'9' -> {
                            if (i == lineStart || !isIdentChar(code[i - 1])) {
                                val end = scanNumber(code, i).coerceAtMost(lineEnd)
                                addStyle(numStyle, i, end)
                                i = end
                            } else i++
                        }
                        else -> {
                            if (ch.isLetter()) {
                                val end = scanIdent(code, i).coerceAtMost(lineEnd)
                                val w = code.substring(i, end)
                                if (w == "true" || w == "false" || w == "null" || w == "yes" || w == "no") {
                                    addStyle(kwStyle, i, end)
                                }
                                i = end
                            } else i++
                        }
                    }
                }
            }
            lineStart = if (nl < 0) n else nl + 1
        }
    }

    private fun highlightToml(code: String, palette: CrushPalette): AnnotatedString = buildAnnotatedString {
        append(code)
        val commentStyle = SpanStyle(color = palette.fgMostSubtle, fontStyle = FontStyle.Italic)
        val sectionStyle = SpanStyle(color = palette.secondary, fontWeight = FontWeight.SemiBold)
        val keyStyle = SpanStyle(color = palette.accent)
        val strStyle = SpanStyle(color = palette.success)
        val numStyle = SpanStyle(color = palette.attention)
        val kwStyle = SpanStyle(color = palette.keyword, fontWeight = FontWeight.Medium)

        var lineStart = 0
        val n = code.length
        while (lineStart < n) {
            val nl = code.indexOf('\n', lineStart)
            val lineEnd = if (nl < 0) n else nl
            var i = lineStart
            while (i < lineEnd && (code[i] == ' ' || code[i] == '\t')) i++
            if (i < lineEnd) {
                when (code[i]) {
                    '#', ';' -> addStyle(commentStyle, i, lineEnd)
                    '[' -> addStyle(sectionStyle, i, lineEnd)
                    else -> {
                        val eq = code.indexOf('=', i)
                        if (eq in (i + 1) until lineEnd) {
                            addStyle(keyStyle, i, eq)
                            i = eq + 1
                        }
                        while (i < lineEnd) {
                            when (val ch = code[i]) {
                                '#' -> {
                                    addStyle(commentStyle, i, lineEnd)
                                    break
                                }
                                '"', '\'' -> {
                                    val end = scanQuoted(code, i, ch).coerceAtMost(lineEnd)
                                    addStyle(strStyle, i, end)
                                    i = end
                                }
                                in '0'..'9' -> {
                                    if (i == lineStart || !isIdentChar(code[i - 1])) {
                                        val end = scanNumber(code, i).coerceAtMost(lineEnd)
                                        addStyle(numStyle, i, end)
                                        i = end
                                    } else i++
                                }
                                else -> {
                                    if (ch.isLetter()) {
                                        val end = scanIdent(code, i).coerceAtMost(lineEnd)
                                        val w = code.substring(i, end)
                                        if (w == "true" || w == "false") addStyle(kwStyle, i, end)
                                        i = end
                                    } else i++
                                }
                            }
                        }
                    }
                }
            }
            lineStart = if (nl < 0) n else nl + 1
        }
    }

    private fun highlightXml(code: String, palette: CrushPalette): AnnotatedString = buildAnnotatedString {
        append(code)
        val commentStyle = SpanStyle(color = palette.fgMostSubtle, fontStyle = FontStyle.Italic)
        val tagStyle = SpanStyle(color = palette.keyword, fontWeight = FontWeight.Medium)
        val attrStyle = SpanStyle(color = palette.accent)
        val strStyle = SpanStyle(color = palette.success)

        var i = 0
        val n = code.length
        while (i < n) {
            if (code.startsWith("<!--", i)) {
                val end = code.indexOf("-->", i + 4).let { if (it < 0) n else it + 3 }
                addStyle(commentStyle, i, end)
                i = end
            } else if (code[i] == '<') {
                val close = code.indexOf('>', i + 1)
                if (close < 0) break
                var j = i + 1
                if (j < close && (code[j] == '/' || code[j] == '?' || code[j] == '!')) j++
                val tagNameStart = j
                while (j < close && (code[j].isLetterOrDigit() || code[j] == '_' || code[j] == '-' || code[j] == ':')) j++
                if (j > tagNameStart) {
                    addStyle(tagStyle, i, j)
                }
                while (j < close) {
                    when (val ch = code[j]) {
                        '"', '\'' -> {
                            val end = scanQuoted(code, j, ch).coerceAtMost(close)
                            addStyle(strStyle, j, end)
                            j = end
                        }
                        else -> {
                            if (ch.isLetter() || ch == '_' || ch == ':') {
                                val aStart = j
                                while (j < close && (code[j].isLetterOrDigit() || code[j] == '_' || code[j] == '-' || code[j] == ':')) j++
                                addStyle(attrStyle, aStart, j)
                            } else j++
                        }
                    }
                }
                addStyle(tagStyle, close, close + 1)
                i = close + 1
            } else {
                i++
            }
        }
    }

    private fun highlightDiff(code: String, palette: CrushPalette): AnnotatedString = buildAnnotatedString {
        append(code)
        val addStyle = SpanStyle(color = palette.diffInsertFg)
        val delStyle = SpanStyle(color = palette.diffDeleteFg)
        val hunkStyle = SpanStyle(color = palette.info, fontWeight = FontWeight.SemiBold)
        val metaStyle = SpanStyle(color = palette.fgMoreSubtle, fontWeight = FontWeight.Medium)

        var start = 0
        val n = code.length
        while (start < n) {
            val nl = code.indexOf('\n', start)
            val end = if (nl < 0) n else nl
            if (start < end) {
                when {
                    code.startsWith("@@", start) -> addStyle(hunkStyle, start, end)
                    code.startsWith("+++", start) || code.startsWith("---", start) || code.startsWith("diff ", start) ->
                        addStyle(metaStyle, start, end)
                    code[start] == '+' -> addStyle(addStyle, start, end)
                    code[start] == '-' -> addStyle(delStyle, start, end)
                }
            }
            start = if (nl < 0) n else nl + 1
        }
    }

    private fun highlightBash(code: String, palette: CrushPalette): AnnotatedString = buildAnnotatedString {
        append(code)
        val commentStyle = SpanStyle(color = palette.fgMostSubtle, fontStyle = FontStyle.Italic)
        val strStyle = SpanStyle(color = palette.success)
        val kwStyle = SpanStyle(color = palette.keyword, fontWeight = FontWeight.Medium)
        val varStyle = SpanStyle(color = palette.secondary)
        val flagStyle = SpanStyle(color = palette.info)
        val numStyle = SpanStyle(color = palette.attention)

        var i = 0
        val n = code.length
        while (i < n) {
            val ch = code[i]
            when {
                ch == '#' && (i == 0 || code[i - 1] == ' ' || code[i - 1] == '\t' || code[i - 1] == '\n') -> {
                    val end = code.indexOf('\n', i).let { if (it < 0) n else it }
                    addStyle(commentStyle, i, end)
                    i = end
                }
                ch == '"' || ch == '\'' || ch == '`' -> {
                    val end = scanQuoted(code, i, ch)
                    addStyle(strStyle, i, end)
                    i = end
                }
                ch == '$' -> {
                    var j = i + 1
                    if (j < n && code[j] == '{') {
                        val close = code.indexOf('}', j + 1)
                        j = if (close > 0) close + 1 else n
                    } else {
                        while (j < n && (isIdentChar(code[j]) || code[j] == '?' || code[j] == '@' || code[j] == '*')) j++
                    }
                    addStyle(varStyle, i, j)
                    i = j
                }
                ch == '-' && (i == 0 || code[i - 1].isWhitespace()) && i + 1 < n && (code[i + 1].isLetter() || code[i + 1] == '-') -> {
                    var j = i + 1
                    while (j < n && (code[j].isLetterOrDigit() || code[j] == '-' || code[j] == '_')) j++
                    addStyle(flagStyle, i, j)
                    i = j
                }
                ch.isDigit() && (i == 0 || !isIdentChar(code[i - 1])) -> {
                    val end = scanNumber(code, i)
                    addStyle(numStyle, i, end)
                    i = end
                }
                ch.isLetter() || ch == '_' -> {
                    val end = scanIdent(code, i)
                    val word = code.substring(i, end)
                    if (word in BASH_KEYWORDS) {
                        addStyle(kwStyle, i, end)
                    }
                    i = end
                }
                else -> i++
            }
        }
    }

    private fun highlightCLikeOrScript(
        code: String,
        lang: String,
        palette: CrushPalette,
    ): AnnotatedString = buildAnnotatedString {
        append(code)
        val keywords = keywordsFor(lang)
        val hasHashComments = lang == "python" || lang == "ruby"
        val hasSqlDashComments = lang == "sql"
        val hasSlashComments = lang != "python" && lang != "ruby"
        val caseInsensitiveKw = lang == "sql"

        val commentStyle = SpanStyle(color = palette.fgMostSubtle, fontStyle = FontStyle.Italic)
        val strStyle = SpanStyle(color = palette.success)
        val kwStyle = SpanStyle(color = palette.keyword, fontWeight = FontWeight.Medium)
        val typeStyle = SpanStyle(color = palette.info)
        val numStyle = SpanStyle(color = palette.attention)
        val annotationStyle = SpanStyle(color = palette.secondary)

        var i = 0
        val n = code.length
        while (i < n) {
            val ch = code[i]
            when {
                hasSlashComments && ch == '/' && i + 1 < n && code[i + 1] == '/' -> {
                    val end = code.indexOf('\n', i).let { if (it < 0) n else it }
                    addStyle(commentStyle, i, end)
                    i = end
                }
                hasSlashComments && ch == '/' && i + 1 < n && code[i + 1] == '*' -> {
                    val end = code.indexOf("*/", i + 2).let { if (it < 0) n else it + 2 }
                    addStyle(commentStyle, i, end)
                    i = end
                }
                hasHashComments && ch == '#' -> {
                    val end = code.indexOf('\n', i).let { if (it < 0) n else it }
                    addStyle(commentStyle, i, end)
                    i = end
                }
                hasSqlDashComments && ch == '-' && i + 1 < n && code[i + 1] == '-' -> {
                    val end = code.indexOf('\n', i).let { if (it < 0) n else it }
                    addStyle(commentStyle, i, end)
                    i = end
                }
                ch == '"' && i + 2 < n && code[i + 1] == '"' && code[i + 2] == '"' -> {
                    val end = code.indexOf("\"\"\"", i + 3).let { if (it < 0) n else it + 3 }
                    addStyle(strStyle, i, end)
                    i = end
                }
                ch == '"' || ch == '\'' || (ch == '`' && (lang == "go" || lang == "javascript" || lang == "typescript" || lang == "kotlin")) -> {
                    val end = if (ch == '`' && lang == "go") {
                        code.indexOf('`', i + 1).let { if (it < 0) n else it + 1 }
                    } else {
                        scanQuoted(code, i, ch)
                    }
                    addStyle(strStyle, i, end)
                    i = end
                }
                ch == '@' && i + 1 < n && (code[i + 1].isLetter() || code[i + 1] == '_') -> {
                    val end = scanIdent(code, i + 1)
                    addStyle(annotationStyle, i, end)
                    i = end
                }
                ch.isDigit() && (i == 0 || !isIdentChar(code[i - 1])) -> {
                    val end = scanNumber(code, i)
                    addStyle(numStyle, i, end)
                    i = end
                }
                ch.isLetter() || ch == '_' -> {
                    val end = scanIdent(code, i)
                    val rawWord = code.substring(i, end)
                    val lookup = if (caseInsensitiveKw) rawWord.uppercase() else rawWord
                    when {
                        lookup in keywords -> addStyle(kwStyle, i, end)
                        lang != "sql" && rawWord.length >= 2 && rawWord[0].isUpperCase() && rawWord.any { it.isLowerCase() } ->
                            addStyle(typeStyle, i, end)
                    }
                    i = end
                }
                else -> i++
            }
        }
    }

    private fun scanQuoted(s: String, start: Int, quote: Char): Int {
        var i = start + 1
        val n = s.length
        while (i < n) {
            val c = s[i]
            if (c == '\\' && i + 1 < n) {
                i += 2
                continue
            }
            if (c == quote) return i + 1
            if (c == '\n' && quote != '`') return i
            i++
        }
        return n
    }

    private fun scanNumber(s: String, start: Int): Int {
        var i = start
        val n = s.length
        if (i < n && s[i] == '-') i++
        if (i + 1 < n && s[i] == '0' && (s[i + 1] == 'x' || s[i + 1] == 'X')) {
            i += 2
            while (i < n && (s[i].isDigit() || s[i] in 'a'..'f' || s[i] in 'A'..'F' || s[i] == '_')) i++
        } else {
            while (i < n && (s[i].isDigit() || s[i] == '_' || s[i] == '.')) i++
            if (i < n && (s[i] == 'e' || s[i] == 'E')) {
                i++
                if (i < n && (s[i] == '+' || s[i] == '-')) i++
                while (i < n && s[i].isDigit()) i++
            }
        }
        while (i < n && (s[i] == 'L' || s[i] == 'f' || s[i] == 'F' || s[i] == 'u' || s[i] == 'U')) i++
        return i
    }

    private fun scanIdent(s: String, start: Int): Int {
        var i = start
        val n = s.length
        while (i < n && isIdentChar(s[i])) i++
        return i
    }

    private fun isIdentChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_'

    private fun findYamlColon(code: String, start: Int, lineEnd: Int): Int {
        var i = start
        while (i < lineEnd) {
            val c = code[i]
            if (c == '"' || c == '\'' || c == '#') return -1
            if (c == ':' && (i + 1 == lineEnd || code[i + 1] == ' ' || code[i + 1] == '\t')) return i
            i++
        }
        return -1
    }

    private fun keywordsFor(lang: String): Set<String> = when (lang) {
        "kotlin" -> KOTLIN_KEYWORDS
        "go" -> GO_KEYWORDS
        "java", "groovy" -> JAVA_KEYWORDS
        "typescript", "javascript" -> TS_KEYWORDS
        "python" -> PYTHON_KEYWORDS
        "rust" -> RUST_KEYWORDS
        "cpp", "csharp" -> CPP_KEYWORDS
        "swift" -> SWIFT_KEYWORDS
        "sql" -> SQL_KEYWORDS
        "css" -> CSS_KEYWORDS
        else -> KOTLIN_KEYWORDS
    }

    private val KOTLIN_KEYWORDS = setOf(
        "package", "import", "class", "interface", "object", "fun", "val", "var", "const",
        "data", "sealed", "enum", "override", "private", "public", "protected", "internal",
        "open", "abstract", "companion", "suspend", "inline", "reified", "operator", "infix",
        "if", "else", "when", "for", "while", "do", "try", "catch", "finally", "throw",
        "return", "break", "continue", "in", "is", "as", "by", "where", "init", "constructor",
        "this", "super", "true", "false", "null", "lateinit", "typealias", "expect", "actual",
    )

    private val GO_KEYWORDS = setOf(
        "package", "import", "func", "type", "struct", "interface", "map", "chan", "var", "const",
        "if", "else", "for", "range", "switch", "case", "default", "select", "go", "defer",
        "return", "break", "continue", "fallthrough", "goto", "true", "false", "nil", "iota",
        "make", "new", "len", "cap", "append", "delete", "copy", "close", "panic", "recover", "error",
    )

    private val JAVA_KEYWORDS = setOf(
        "package", "import", "class", "interface", "enum", "record", "extends", "implements",
        "public", "private", "protected", "static", "final", "abstract", "synchronized", "volatile",
        "void", "boolean", "byte", "short", "int", "long", "float", "double", "char", "var",
        "if", "else", "switch", "case", "default", "for", "while", "do", "try", "catch", "finally",
        "throw", "throws", "return", "break", "continue", "new", "this", "super", "instanceof",
        "true", "false", "null", "def",
    )

    private val TS_KEYWORDS = setOf(
        "import", "export", "from", "default", "as", "type", "interface", "class", "extends",
        "implements", "function", "const", "let", "var", "async", "await", "return", "yield",
        "if", "else", "switch", "case", "for", "of", "in", "while", "do", "try", "catch", "finally",
        "throw", "new", "this", "super", "typeof", "keyof", "readonly", "public", "private",
        "protected", "static", "abstract", "enum", "namespace", "true", "false", "null", "undefined",
    )

    private val PYTHON_KEYWORDS = setOf(
        "def", "class", "import", "from", "as", "return", "yield", "async", "await", "lambda",
        "if", "elif", "else", "for", "while", "in", "not", "and", "or", "is", "try", "except",
        "finally", "raise", "with", "pass", "break", "continue", "global", "nonlocal", "assert",
        "del", "match", "case", "True", "False", "None", "self",
    )

    private val RUST_KEYWORDS = setOf(
        "fn", "let", "mut", "const", "static", "pub", "mod", "use", "crate", "super", "self", "Self",
        "struct", "enum", "trait", "impl", "type", "where", "for", "in", "loop", "while", "if",
        "else", "match", "return", "break", "continue", "async", "await", "move", "ref", "unsafe",
        "extern", "as", "dyn", "true", "false",
    )

    private val CPP_KEYWORDS = setOf(
        "include", "define", "ifdef", "ifndef", "endif", "pragma", "namespace", "using", "class",
        "struct", "enum", "union", "template", "typename", "public", "private", "protected",
        "virtual", "override", "final", "const", "constexpr", "static", "extern", "inline", "auto",
        "void", "bool", "int", "long", "short", "float", "double", "char", "unsigned", "signed",
        "if", "else", "switch", "case", "default", "for", "while", "do", "try", "catch", "throw",
        "return", "break", "continue", "new", "delete", "this", "nullptr", "true", "false", "null",
        "async", "await", "var", "record", "readonly", "sealed", "internal",
    )

    private val SWIFT_KEYWORDS = setOf(
        "import", "class", "struct", "enum", "protocol", "extension", "func", "let", "var",
        "init", "deinit", "public", "private", "fileprivate", "internal", "open", "static",
        "override", "mutating", "async", "await", "throws", "try", "catch", "guard", "defer",
        "if", "else", "switch", "case", "default", "for", "in", "while", "repeat", "return",
        "break", "continue", "self", "Self", "super", "true", "false", "nil",
    )

    private val BASH_KEYWORDS = setOf(
        "if", "then", "else", "elif", "fi", "for", "in", "do", "done", "while", "until",
        "case", "esac", "function", "return", "exit", "local", "export", "unset", "readonly",
        "set", "shift", "source", "echo", "printf", "cd", "pwd", "ls", "grep", "rg", "find",
        "sed", "awk", "cat", "head", "tail", "git", "go", "gradle", "gradlew", "npm", "pnpm",
        "yarn", "python", "python3", "cargo", "docker", "kubectl", "true", "false",
    )

    private val SQL_KEYWORDS = setOf(
        "SELECT", "FROM", "WHERE", "JOIN", "INNER", "LEFT", "RIGHT", "OUTER", "ON", "AS",
        "INSERT", "INTO", "VALUES", "UPDATE", "SET", "DELETE", "CREATE", "TABLE", "INDEX",
        "ALTER", "DROP", "ORDER", "BY", "GROUP", "HAVING", "LIMIT", "OFFSET", "DISTINCT",
        "AND", "OR", "NOT", "IN", "IS", "NULL", "TRUE", "FALSE", "CASE", "WHEN", "THEN",
        "ELSE", "END", "UNION", "ALL", "PRIMARY", "KEY", "FOREIGN", "REFERENCES", "DEFAULT",
    )

    private val CSS_KEYWORDS = setOf(
        "display", "position", "flex", "grid", "color", "background", "border", "margin",
        "padding", "width", "height", "font", "important", "none", "auto", "solid", "inherit",
    )
}
