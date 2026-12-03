package baron.actions.menu

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.nativeKeyCode
import baron.language.Mnemonic
import java.awt.event.KeyEvent

object MnemonicKey {
    fun matches(mnemonic: Mnemonic, key: Key): Boolean =
        key.nativeKeyCode == KeyEvent.getExtendedKeyCodeForChar(mnemonic.letter.code)
}
