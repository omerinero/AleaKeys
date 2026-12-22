package io.github.omerinero.aleakeys

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import io.github.omerinero.aleakeys.internal.engine.Numerals
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/** The keys write 0 to 9 whatever digits they show. The digits depend on the data of the system. */
class NumeralsTest : KeyboardViewTest(AleaConfig()) {
    override fun viewContext(activity: Activity): Context {
        val configuration = Configuration(activity.resources.configuration)
        configuration.setLocale(Locale.forLanguageTag("ar-EG"))
        return activity.createConfigurationContext(configuration)
    }

    @Test
    fun everyLanguageHasTheDigitsOfTheSpec() {
        val text = NumeralsTest::class.java.classLoader!!.getResource("numerals.json")!!.readText()
        val cases = JSONObject(text).getJSONArray("cases")
        val (expected, actual) = List(cases.length()) { index ->
            val case = cases.getJSONObject(index)
            val setting = AleaNumerals.entries.single { it.name.equals(case.getString("numerals"), ignoreCase = true) }
            val locale = case.getString("locale")
            val numerals = Numerals(setting, Locale.forLanguageTag(locale))
            val digits = ('0'..'9').joinToString("") { numerals.localize(it.toString()) }
            "$locale ${case.getString("digits")}" to "$locale $digits"
        }.unzip()
        assertEquals(expected, actual)
    }

    @Test
    fun theKeysShowTheDigitsOfTheLanguageAndWriteAscii() {
        listOf("\u0661", "\u0662", "\u0660", "\u0669").forEach(::tap)
        tap("\u062A\u0623\u0643\u064A\u062F")
        assertEquals(listOf("1209"), submitted)
    }
}
