package baron.language

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextDecoration
import java.awt.event.KeyEvent

class Mnemonic(
    val text: String,
    private val index: Int
) {
    val letter get() = text[index]

    fun matches(key: Key) =
        key.nativeKeyCode == KeyEvent.getExtendedKeyCodeForChar(letter.code)

    fun underlined() =
        AnnotatedString.Builder(text)
            .apply {
                addStyle(SpanStyle(textDecoration = TextDecoration.Underline), index, index + 1)
            }
            .toAnnotatedString()

    companion object {
        fun parse(marked: String) =
            marked.indexOf('_')
                .let { at ->
                    if (at < 0 || at == marked.lastIndex) Mnemonic(marked, 0) else Mnemonic(
                        marked.removeRange(at, at + 1),
                        at
                    )
                }
    }
}
