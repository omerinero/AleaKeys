package io.github.omerinero.aleakeys.reactnative

import com.facebook.react.bridge.JSApplicationIllegalArgumentException
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.ReadableType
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

/** The values given from JavaScript. The others keep the defaults of the native library. */
internal data class AleaOptions(val config: AleaConfig, val length: IntRange) {
    companion object {
        /** Throws if a value is not valid, instead of using a default that could be less secure. */
        fun parse(map: ReadableMap?): AleaOptions {
            val options = Values(map ?: fail("options"), "options")
            val config = options.map("config")?.let(::config) ?: AleaConfig()
            val length = options.map("length")?.let {
                val min = it.int("min") ?: fail("length.min")
                val max = it.int("max") ?: fail("length.max")
                it.finish()
                if (min < 1 || min > max || max > MAXIMUM_LENGTH) fail("length")
                min..max
            }
            options.finish()
            return AleaOptions(config, length ?: config.profile.defaultLength)
        }

        private fun config(values: Values): AleaConfig {
            val base = AleaConfig(values.enum<AleaProfile>("profile") ?: AleaProfile.Pin)
            return base.copy(
                layout = values.enum<AleaLayout>("layout") ?: base.layout,
                shuffle = values.enum<AleaShuffle>("shuffle") ?: base.shuffle,
                shuffleModifierKeys = values.boolean("shuffleModifierKeys") ?: base.shuffleModifierKeys,
                showSpaceKey = values.boolean("showSpaceKey") ?: base.showSpaceKey,
                shuffleSpace = values.boolean("shuffleSpace") ?: base.shuffleSpace,
                showNewlineKey = values.boolean("showNewlineKey") ?: base.showNewlineKey,
                showReshuffleKey = values.boolean("showReshuffleKey") ?: base.showReshuffleKey,
                actionKey = values.enum<AleaActionKey>("actionKey") ?: base.actionKey,
                haptics = values.enum<AleaHaptics>("haptics") ?: base.haptics,
                blockScreenCapture = values.boolean("blockScreenCapture") ?: base.blockScreenCapture,
                theme = values.map("theme")?.let { theme(it, base.theme) } ?: base.theme,
                reshuffleKeyPosition = values.enum<AleaReshuffleKeyPosition>("reshuffleKeyPosition")
                    ?: base.reshuffleKeyPosition,
                numerals = values.enum<AleaNumerals>("numerals") ?: base.numerals,
            ).also { values.finish() }
        }

        private fun theme(values: Values, base: AleaTheme) = base.copy(
            lightColors = values.map("lightColors")?.let { colors(it, base.lightColors) } ?: base.lightColors,
            darkColors = values.map("darkColors")?.let { colors(it, base.darkColors) } ?: base.darkColors,
            labelSize = values.size("labelSize") ?: base.labelSize,
            keyHeight = values.size("keyHeight") ?: base.keyHeight,
            keySpacing = values.size("keySpacing", allowsZero = true) ?: base.keySpacing,
            cornerRadius = values.size("cornerRadius", allowsZero = true) ?: base.cornerRadius,
        ).also { values.finish() }

        private fun colors(values: Values, base: AleaColors) = AleaColors(
            background = values.color("background") ?: base.background,
            key = values.color("key") ?: base.key,
            label = values.color("label") ?: base.label,
        ).also { values.finish() }
    }
}

/** The native buffer reserves the memory for the longest input at once. */
private const val MAXIMUM_LENGTH = 65_536

/** Larger than any screen. */
private const val MAXIMUM_SIZE = 1_000.0

private fun fail(name: String): Nothing = throw JSApplicationIllegalArgumentException("AleaKeys: $name is not valid")

/** Reads typed values. `null` means that the value was not given. */
private class Values(private val map: ReadableMap, private val name: String) {
    private val read = mutableSetOf<String>()

    fun map(key: String) = value(key, ReadableType.Map) { map.getMap(it) }?.let { Values(it, "$name.$key") }

    fun boolean(key: String) = value(key, ReadableType.Boolean, map::getBoolean)

    fun int(key: String): Int? = number(key)?.let {
        if (it % 1 != 0.0 || it !in 0.0..Int.MAX_VALUE.toDouble()) fail("$name.$key")
        it.toInt()
    }

    fun size(key: String, allowsZero: Boolean = false): Float? = number(key)?.let {
        // NaN is not in the range either.
        if (it !in 0.0..MAXIMUM_SIZE || (it == 0.0 && !allowsZero)) fail("$name.$key")
        it.toFloat()
    }

    /** ARGB, as an unsigned number. */
    fun color(key: String): Int? = number(key)?.let {
        if (it % 1 != 0.0 || it !in 0.0..0xFFFFFFFF.toDouble()) fail("$name.$key")
        it.toLong().toInt()
    }

    /** The JavaScript names are those of the enum, with a lowercase first letter. */
    inline fun <reified E : Enum<E>> enum(key: String): E? = string(key)?.let { value ->
        enumValues<E>().find { it.name.replaceFirstChar(Char::lowercaseChar) == value } ?: fail("$name.$key")
    }

    fun string(key: String) = value(key, ReadableType.String, map::getString)

    /** Must be called at the end: a name that nobody read is a mistake. */
    fun finish() {
        map.entryIterator.forEach { if (it.key !in read) fail("$name.${it.key}") }
    }

    private fun number(key: String) = value(key, ReadableType.Number, map::getDouble)

    private fun <T : Any> value(key: String, type: ReadableType, get: (String) -> T?): T? {
        read += key
        if (!map.hasKey(key)) return null
        if (map.getType(key) != type) fail("$name.$key")
        return get(key)
    }
}
