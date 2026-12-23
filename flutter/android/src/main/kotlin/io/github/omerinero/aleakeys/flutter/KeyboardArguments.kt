package io.github.omerinero.aleakeys.flutter

import io.github.omerinero.aleakeys.AleaActionKey
import io.github.omerinero.aleakeys.AleaColors
import io.github.omerinero.aleakeys.AleaConfig
import io.github.omerinero.aleakeys.AleaHaptics
import io.github.omerinero.aleakeys.AleaLayout
import io.github.omerinero.aleakeys.AleaNumerals
import io.github.omerinero.aleakeys.AleaProfile
import io.github.omerinero.aleakeys.AleaReshuffleKeyPosition
import io.github.omerinero.aleakeys.AleaShuffle
import io.github.omerinero.aleakeys.AleaTheme

internal class InvalidArgument(message: String) : Exception(message)

/**
 * The arguments of `start`. Missing values keep the defaults of the library, and values that are not
 * valid are errors: they never fall back to a default.
 */
internal class KeyboardArguments(arguments: Any?) {
    val config: AleaConfig
    val length: IntRange?

    init {
        val values = Values(arguments, "arguments")
        config = values.map("config")?.let(::config) ?: AleaConfig()
        length = values.map("length")?.let { length ->
            val min = length.value<Int>("min")
            val max = length.value<Int>("max")
            if (min == null || max == null || min < 1 || max < min || max > MAXIMUM_LENGTH) {
                throw InvalidArgument("length must satisfy 1 <= min <= max <= $MAXIMUM_LENGTH")
            }
            min..max
        }
    }

    private fun config(values: Values): AleaConfig {
        val defaults = values.option("profile", profiles)?.let { AleaConfig(it) } ?: AleaConfig()
        return defaults.copy(
            layout = values.option("layout", layouts) ?: defaults.layout,
            shuffle = values.option("shuffle", shuffles) ?: defaults.shuffle,
            shuffleModifierKeys = values.value("shuffleModifierKeys") ?: defaults.shuffleModifierKeys,
            showSpaceKey = values.value("showSpaceKey") ?: defaults.showSpaceKey,
            shuffleSpace = values.value("shuffleSpace") ?: defaults.shuffleSpace,
            showNewlineKey = values.value("showNewlineKey") ?: defaults.showNewlineKey,
            showReshuffleKey = values.value("showReshuffleKey") ?: defaults.showReshuffleKey,
            actionKey = values.option("actionKey", actionKeys) ?: defaults.actionKey,
            haptics = values.option("haptics", haptics) ?: defaults.haptics,
            blockScreenCapture = values.value("blockScreenCapture") ?: defaults.blockScreenCapture,
            theme = values.map("theme")?.let { theme(it, defaults.theme) } ?: defaults.theme,
            reshuffleKeyPosition = values.option("reshuffleKeyPosition", reshuffleKeyPositions)
                ?: defaults.reshuffleKeyPosition,
            numerals = values.option("numerals", numerals) ?: defaults.numerals,
        )
    }

    private fun theme(values: Values, defaults: AleaTheme) = defaults.copy(
        lightColors = values.map("lightColors")?.let { colors(it, defaults.lightColors) } ?: defaults.lightColors,
        darkColors = values.map("darkColors")?.let { colors(it, defaults.darkColors) } ?: defaults.darkColors,
        labelSize = values.size("labelSize") ?: defaults.labelSize,
        keyHeight = values.size("keyHeight") ?: defaults.keyHeight,
        keySpacing = values.size("keySpacing", canBeZero = true) ?: defaults.keySpacing,
        cornerRadius = values.size("cornerRadius", canBeZero = true) ?: defaults.cornerRadius,
    )

    private fun colors(values: Values, defaults: AleaColors) = AleaColors(
        background = values.color("background") ?: defaults.background,
        key = values.color("key") ?: defaults.key,
        label = values.color("label") ?: defaults.label,
    )
}

/** The native buffer reserves the memory for the longest input at once. */
private const val MAXIMUM_LENGTH = 65_536

/** Larger than any screen. */
private const val MAXIMUM_SIZE = 1_000.0

// Written out because the names of the constants may be changed when the app is minified.
private val profiles =
    mapOf("pin" to AleaProfile.Pin, "password" to AleaProfile.Password, "message" to AleaProfile.Message)
private val layouts = mapOf("numeric" to AleaLayout.Numeric, "alphanumeric" to AleaLayout.Alphanumeric)
private val shuffles = mapOf(
    "never" to AleaShuffle.Never,
    "onShow" to AleaShuffle.OnShow,
    "onEachWord" to AleaShuffle.OnEachWord,
    "onEachKeystroke" to AleaShuffle.OnEachKeystroke,
)
private val actionKeys = mapOf("confirm" to AleaActionKey.Confirm, "send" to AleaActionKey.Send)
private val haptics = mapOf("none" to AleaHaptics.None, "uniform" to AleaHaptics.Uniform)
private val reshuffleKeyPositions =
    mapOf("inline" to AleaReshuffleKeyPosition.Inline, "top" to AleaReshuffleKeyPosition.Top)
private val numerals = mapOf("automatic" to AleaNumerals.Automatic, "latin" to AleaNumerals.Latin)

/** Reads the values of a map. `null` means that the value was not given. */
private class Values(values: Any?, name: String) {
    private val values = values as? Map<*, *> ?: throw InvalidArgument("$name must be a map")

    inline fun <reified T> value(name: String): T? {
        val value = values[name] ?: return null
        return value as? T ?: throw InvalidArgument("$name has the wrong type")
    }

    fun map(name: String): Values? = values[name]?.let { Values(it, name) }

    fun <T> option(name: String, options: Map<String, T>): T? {
        val value = value<String>(name) ?: return null
        return options[value] ?: throw InvalidArgument("$name has an unknown value")
    }

    fun size(name: String, canBeZero: Boolean = false): Float? {
        val value = value<Double>(name) ?: return null
        if (value <= MAXIMUM_SIZE && (value > 0 || canBeZero && value == 0.0)) return value.toFloat()
        throw InvalidArgument("$name must be ${if (canBeZero) "0 or more" else "greater than 0"}, up to $MAXIMUM_SIZE")
    }

    /** Colors are ARGB integers. The channel sends the opaque ones as `Long`. */
    fun color(name: String): Int? {
        val value = value<Number>(name)?.toLong() ?: return null
        if (value !in 0..0xFFFFFFFF) throw InvalidArgument("$name is not a color")
        return value.toInt()
    }
}
