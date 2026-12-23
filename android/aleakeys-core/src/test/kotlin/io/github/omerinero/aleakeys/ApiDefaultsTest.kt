package io.github.omerinero.aleakeys

import io.github.omerinero.aleakeys.internal.engine.DeleteRepeat
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

/** The default values must be the ones in `test-resources/defaults.json`, which both platforms test. */
class ApiDefaultsTest {
    private val spec = readTestResource("defaults.json")

    @Test
    fun configurationDefaultsMatchTheSpec() {
        for (profile in AleaProfile.entries) {
            val config = AleaConfig(profile)
            val values = mapOf(
                "profile" to AleaConfig().profile,
                "layout" to config.layout,
                "shuffle" to config.shuffle,
                "shuffleModifierKeys" to config.shuffleModifierKeys,
                "showSpaceKey" to config.showSpaceKey,
                "shuffleSpace" to config.shuffleSpace,
                "showNewlineKey" to config.showNewlineKey,
                "showReshuffleKey" to config.showReshuffleKey,
                "actionKey" to config.actionKey,
                "haptics" to config.haptics,
                "blockScreenCapture" to config.blockScreenCapture,
                "reshuffleKeyPosition" to config.reshuffleKeyPosition,
                "numerals" to config.numerals,
            )
            assertEquals(defaults("AleaConfig", profile), values.mapValues { (_, value) -> value.text })
        }
    }

    @Test
    fun defaultLengthsMatchTheSpec() {
        for (profile in AleaProfile.entries) {
            val length = profile.defaultLength
            assertEquals(defaults("AleaProfile", profile), mapOf("defaultLength" to "${length.first}...${length.last}"))
        }
    }

    @Test
    fun themeDefaultsMatchTheSpec() {
        val theme = AleaTheme()
        val values = mapOf(
            "labelSize" to theme.labelSize,
            "keyHeight" to theme.keyHeight,
            "keySpacing" to theme.keySpacing,
            "cornerRadius" to theme.cornerRadius,
        )
        assertEquals(defaults("AleaTheme"), values.mapValues { (_, value) -> value.toInt().toString() })
    }

    @Test
    fun deleteRepeatMatchesTheSpec() {
        val values = mapOf(
            "delayMilliseconds" to DeleteRepeat.DELAY_MILLISECONDS,
            "intervalMilliseconds" to DeleteRepeat.INTERVAL_MILLISECONDS,
        )
        assertEquals(defaults("DeleteRepeat"), values.mapValues { (_, value) -> value.toString() })
    }

    private fun defaults(type: String, profile: AleaProfile? = null): Map<String, String> {
        val members = spec.getJSONObject(type)
        return members.keys().asSequence().associateWith { name ->
            val default = members.get(name)
            val value = if (default is JSONObject) default.get(checkNotNull(profile).name.lowercase()) else default
            value.toString()
        }
    }

    private val Any.text: String
        get() = if (this is Enum<*>) name.replaceFirstChar { it.lowercase() } else toString()
}
