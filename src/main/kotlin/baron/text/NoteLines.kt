package baron.text

import androidx.compose.ui.text.TextRange

object NoteLines {
    fun noteRange(text: String, fields: Int): TextRange {
        val start = text.split('\n')
            .take(fields)
            .sumOf { it.length + 1 }
            .coerceAtMost(text.length)
        return TextRange(start, text.length)
    }

    fun editsNote(old: String, new: String, note: TextRange): Boolean {
        val tail = old.substring(note.end)
        if (!new.endsWith(tail)) return false
        val prefix = minOf(old.commonPrefixWith(new).length, note.end, new.length - tail.length)
        val suffix = old.drop(prefix)
            .commonSuffixWith(new.drop(prefix)).length
        val inserted = new.substring(prefix, new.length - suffix)
        return prefix >= note.start && '\t' !in inserted && '\r' !in inserted
    }
}
