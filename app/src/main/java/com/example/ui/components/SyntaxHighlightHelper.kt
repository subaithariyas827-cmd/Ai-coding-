package com.example.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.ui.theme.SyntaxColors

private val KEYWORD_REGEX = Regex(
    "\\b(fun|val|var|def|class|struct|interface|enum|import|from|export|default|const|let|" +
        "if|else|elif|for|while|do|switch|case|break|continue|return|try|catch|finally|throw|" +
        "async|await|function|public|private|static|void|int|float|double|string|bool|boolean|" +
        "true|false|null|None|True|False|SELECT|FROM|WHERE|WITH|AS|ORDER|BY|DESC|ASC|UNION|ALL|JOIN|ON|GROUP|LIMIT|echo|fi|done)\\b"
)
private val STRING_REGEX = Regex("\"([^\"\\\\]|\\\\.)*\"|'([^'\\\\]|\\\\.)*'|`([^`\\\\]|\\\\.)*`")
private val COMMENT_REGEX = Regex("(//.*|#.*|--.*|/\\*[\\s\\S]*?\\*/)")
private val NUMBER_REGEX = Regex("\\b\\d+(\\.\\d+)?\\b")
private val FUNCTION_REGEX = Regex("\\b([a-zA-Z_][a-zA-Z0-9_]*)(?=\\()")

class CodeSyntaxVisualTransformation(
    private val colors: SyntaxColors,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val builder = AnnotatedString.Builder(raw)

        FUNCTION_REGEX.findAll(raw).forEach { match ->
            builder.addStyle(
                SpanStyle(color = colors.functionCall),
                match.range.first,
                match.range.last + 1
            )
        }

        NUMBER_REGEX.findAll(raw).forEach { match ->
            builder.addStyle(
                SpanStyle(color = colors.numberLiteral),
                match.range.first,
                match.range.last + 1
            )
        }

        KEYWORD_REGEX.findAll(raw).forEach { match ->
            builder.addStyle(
                SpanStyle(color = colors.keyword, fontWeight = FontWeight.Medium),
                match.range.first,
                match.range.last + 1
            )
        }

        STRING_REGEX.findAll(raw).forEach { match ->
            builder.addStyle(
                SpanStyle(color = colors.stringLiteral),
                match.range.first,
                match.range.last + 1
            )
        }

        COMMENT_REGEX.findAll(raw).forEach { match ->
            builder.addStyle(
                SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic),
                match.range.first,
                match.range.last + 1
            )
        }

        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}
