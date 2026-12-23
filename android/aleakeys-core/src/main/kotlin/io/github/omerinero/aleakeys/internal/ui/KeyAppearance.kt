package io.github.omerinero.aleakeys.internal.ui

import android.content.res.Resources
import io.github.omerinero.aleakeys.R
import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi
import io.github.omerinero.aleakeys.internal.engine.Numerals
import io.github.omerinero.aleakeys.internal.engine.ShiftState
import io.github.omerinero.aleakeys.internal.model.Key
import io.github.omerinero.aleakeys.internal.model.KeyRole
import io.github.omerinero.aleakeys.internal.model.PageId

/**
 * Text drawn on the key, with the digits of [numerals]. U+FE0E selects the monochrome text style instead of
 * an emoji.
 */
@InternalAleaKeysApi
public fun Key.label(shift: ShiftState, numerals: Numerals): String = when (role) {
    KeyRole.Character -> numerals.localize(if (shift == ShiftState.Off) display else shiftedDisplay)
    KeyRole.PageSwitch -> display
    KeyRole.Space -> "\u2423"
    KeyRole.Newline -> "\u21B5\uFE0E"
    KeyRole.Shift -> if (shift == ShiftState.Locked) "\u21EA" else "\u21E7"
    KeyRole.Delete -> "\u232B\uFE0E"
    KeyRole.Confirm -> "\u2713\uFE0E"
    KeyRole.Send -> "\u27A4\uFE0E"
    KeyRole.Reshuffle -> "\u21C4\uFE0E"
}

/** Size of the label relative to the one of the theme. Words do not fit in a key at full size. */
@InternalAleaKeysApi
public val Key.labelScale: Float get() = if (role == KeyRole.PageSwitch) 0.6f else 1f

/**
 * Label for screen readers.
 *
 * Screen reader announcements reveal the keys audibly. This is an accepted trade-off: without labels
 * the keyboard would be unusable with TalkBack.
 */
@InternalAleaKeysApi
public fun Key.accessibilityLabel(resources: Resources, shift: ShiftState, numerals: Numerals): String {
    val id = when (role) {
        KeyRole.Character -> return label(shift, numerals)
        KeyRole.Space -> R.string.aleakeys_space
        KeyRole.Newline -> R.string.aleakeys_newline
        KeyRole.Shift -> when (shift) {
            ShiftState.Off -> R.string.aleakeys_shift
            ShiftState.Once -> R.string.aleakeys_shift_on
            ShiftState.Locked -> R.string.aleakeys_caps_lock_on
        }
        KeyRole.PageSwitch -> when (checkNotNull(page)) {
            PageId.Letters -> R.string.aleakeys_letters
            PageId.Digits -> R.string.aleakeys_digits
            PageId.Symbols -> R.string.aleakeys_symbols
        }
        KeyRole.Delete -> R.string.aleakeys_delete
        KeyRole.Confirm -> R.string.aleakeys_confirm
        KeyRole.Send -> R.string.aleakeys_send
        KeyRole.Reshuffle -> R.string.aleakeys_reshuffle
    }
    return resources.getString(id)
}
