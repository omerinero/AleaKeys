package io.github.omerinero.aleakeys

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Libraries compiled with version 1.0.0 call these members, which source code can no longer see. The compiler
 * passes the values that were not given as a bit mask.
 */
class BinaryCompatibilityTest {
    private val config = AleaConfig::class.java
    private val boolean = Boolean::class.javaPrimitiveType!!
    private val int = Int::class.javaPrimitiveType!!
    private val parameters = arrayOf(
        AleaProfile::class.java, AleaLayout::class.java, AleaShuffle::class.java, boolean, boolean, boolean, boolean,
        boolean, AleaActionKey::class.java, AleaHaptics::class.java, boolean, AleaTheme::class.java,
    )
    private val allButProfile = 0b1111_1111_1110

    @Test
    fun constructorOfVersion100() {
        val marker = Class.forName("kotlin.jvm.internal.DefaultConstructorMarker")
        val constructor = config.getDeclaredConstructor(*parameters, int, marker)
        for (profile in AleaProfile.entries) {
            val result = constructor.newInstance(*valuesWith(profile), allButProfile, null)
            assertEquals(AleaConfig(profile), result)
        }

        val values = valuesOf(AleaConfig(AleaProfile.Message, haptics = AleaHaptics.Uniform))
        val result = config.getDeclaredConstructor(*parameters).newInstance(*values)
        assertEquals(AleaConfig(AleaProfile.Message, haptics = AleaHaptics.Uniform), result)
    }

    @Test
    fun copyOfVersion100KeepsTheNewValues() {
        val original = AleaConfig(
            AleaProfile.Password,
            reshuffleKeyPosition = AleaReshuffleKeyPosition.Top,
            numerals = AleaNumerals.Latin,
        )
        val copyWithDefaults = config.getDeclaredMethod("copy\$default", config, *parameters, int, Any::class.java)
        val result = copyWithDefaults.invoke(null, original, *valuesWith(AleaProfile.Pin), allButProfile, null)
        assertEquals(original.copy(profile = AleaProfile.Pin), result)

        val values = valuesOf(original.copy(shuffle = AleaShuffle.OnEachWord))
        val copy = config.getDeclaredMethod("copy", *parameters).invoke(original, *values)
        assertEquals(original.copy(shuffle = AleaShuffle.OnEachWord), copy)
    }

    private fun valuesWith(profile: AleaProfile): Array<Any?> =
        arrayOf(profile, null, null, false, false, false, false, false, null, null, false, null)

    private fun valuesOf(config: AleaConfig): Array<Any?> = with(config) {
        arrayOf(
            profile, layout, shuffle, shuffleModifierKeys, showSpaceKey, shuffleSpace, showNewlineKey,
            showReshuffleKey, actionKey, haptics, blockScreenCapture, theme,
        )
    }
}
