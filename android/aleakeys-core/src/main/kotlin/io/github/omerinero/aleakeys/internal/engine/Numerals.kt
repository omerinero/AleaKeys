package io.github.omerinero.aleakeys.internal.engine

import io.github.omerinero.aleakeys.AleaNumerals
import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi
import java.text.DecimalFormatSymbols
import java.util.Locale

/** The digits that the keys show. Only labels use them: the keys always write 0 to 9. */
@InternalAleaKeysApi
public class Numerals(numerals: AleaNumerals, locale: Locale) {
    // Decimal digits are consecutive in Unicode. The zero of other systems, such as the Chinese one, is not a
    // decimal digit, and other characters follow it.
    private val zero = when (numerals) {
        AleaNumerals.Automatic -> DecimalFormatSymbols.getInstance(locale).zeroDigit.takeIf(Char::isDigit) ?: '0'
        AleaNumerals.Latin -> '0'
    }

    /** [label] with the digits of this numbering system. Only a single digit changes. */
    public fun localize(label: String): String {
        val digit = label.singleOrNull()?.takeIf { it in '0'..'9' } ?: return label
        return (zero + (digit - '0')).toString()
    }
}
