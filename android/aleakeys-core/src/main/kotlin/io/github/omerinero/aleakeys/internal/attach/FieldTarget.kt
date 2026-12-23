package io.github.omerinero.aleakeys.internal.attach

import android.widget.EditText
import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi
import java.text.BreakIterator

/** Writes into a text field. [onDismiss] ends the editing. */
internal class FieldTarget(private val editText: EditText, private val onDismiss: () -> Unit) : InputTarget {
    override val length: Int get() = editText.length()

    override fun deliver(bytes: List<Byte>) {
        val (start, end) = selection()
        editText.text.replace(start, end, bytes.toByteArray().decodeToString())
    }

    override fun deleteLast() {
        val (start, end) = selection()
        editText.text.delete(deletionStart(editText.text, start, end), end)
    }

    override fun submit(dismiss: Boolean): Boolean {
        if (dismiss) onDismiss()
        return true
    }

    override fun wipe() = Unit

    private fun selection(): Pair<Int, Int> {
        val start = editText.selectionStart
        val end = editText.selectionEnd
        // The selection is -1 when the field has no cursor. Text is then added at the end.
        if (start < 0 || end < 0) return length to length
        return minOf(start, end) to maxOf(start, end)
    }
}

/**
 * Where Delete starts removing text: the selection, or else the whole character before the cursor, as on
 * iOS. A character is an extended grapheme cluster, so an emoji with a skin tone or a flag goes at once.
 */
@InternalAleaKeysApi
public fun deletionStart(text: CharSequence, start: Int, end: Int): Int {
    if (start != end || start == 0) return start
    val characters = BreakIterator.getCharacterInstance()
    characters.setText(text.toString())
    return characters.preceding(start)
}
