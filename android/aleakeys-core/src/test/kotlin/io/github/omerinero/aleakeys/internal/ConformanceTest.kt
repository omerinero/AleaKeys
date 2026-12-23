package io.github.omerinero.aleakeys.internal

import io.github.omerinero.aleakeys.AleaConfig
import io.github.omerinero.aleakeys.AleaEvent
import io.github.omerinero.aleakeys.AleaSecureBuffer
import io.github.omerinero.aleakeys.enumOf
import io.github.omerinero.aleakeys.hex
import io.github.omerinero.aleakeys.id
import io.github.omerinero.aleakeys.internal.attach.KeyboardSession
import io.github.omerinero.aleakeys.internal.attach.SecureTarget
import io.github.omerinero.aleakeys.internal.attach.deletionStart
import io.github.omerinero.aleakeys.internal.engine.KeyboardEffect
import io.github.omerinero.aleakeys.internal.engine.KeyboardEvent
import io.github.omerinero.aleakeys.internal.engine.KeyboardState
import io.github.omerinero.aleakeys.internal.engine.KeyboardStateMachine
import io.github.omerinero.aleakeys.internal.engine.Numerals
import io.github.omerinero.aleakeys.internal.engine.RandomSource
import io.github.omerinero.aleakeys.internal.engine.Shuffler
import io.github.omerinero.aleakeys.internal.engine.TouchGuard
import io.github.omerinero.aleakeys.internal.model.Key
import io.github.omerinero.aleakeys.internal.model.KeyRole
import io.github.omerinero.aleakeys.internal.spec.LayoutSpec
import io.github.omerinero.aleakeys.ints
import io.github.omerinero.aleakeys.key
import io.github.omerinero.aleakeys.objects
import io.github.omerinero.aleakeys.readTestResource
import io.github.omerinero.aleakeys.strings
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/** Runs every case of `test-resources/`, which both platforms must pass. */
class ConformanceTest {
    @Test
    fun shuffle() = forEachCase("shuffle") { case ->
        val source = ReplaySource(case)
        val items = List(case.getInt("count")) { it }
        assertEquals(case.getJSONArray("expected").ints(), Shuffler(source).shuffle(items))
        assertEquals(case.getInt("unusedBytes"), source.remaining)
    }

    @Test
    fun policies() = runStateMachine("policies")

    @Test
    fun pages() = runStateMachine("pages")

    @Test
    fun shift() = runStateMachine("shift")

    @Test
    fun modifiersAndSpace() = runStateMachine("modifiers-space")

    @Test
    fun delete() = runStateMachine("delete")

    @Test
    fun acceptedInput() = runStateMachine("accepted-input")

    @Test
    fun topBar() = runStateMachine("top-bar")

    @Test
    fun numerals() = forEachCase("numerals", name = "locale") { case ->
        val numerals = Numerals(enumOf(case.getString("numerals")), Locale.forLanguageTag(case.getString("locale")))
        assertEquals(case.getString("digits"), ('0'..'9').joinToString("") { numerals.localize(it.toString()) })
        for (label in listOf("a", "+", "", "123")) assertEquals(label, numerals.localize(label))
    }

    @Test
    fun secureBuffers() = forEachCase("secure-buffer", "buffers") { case ->
        val buffer = AleaSecureBuffer(case.getInt("capacity"))
        for (step in case.getJSONArray("steps").objects()) {
            val accepted = when (val operation = step.getString("operation")) {
                "append" -> buffer.append(step.getString("bytes").hexToByteArray().asList())
                "removeLast" -> buffer.removeLast()
                "wipe" -> buffer.wipe().let { null }
                else -> error(operation)
            }
            assertEquals(step.opt("accepted"), accepted)
            assertEquals(step.getString("content"), buffer.withBytes { it.toHexString() })
            assertEquals(step.getString("storage"), buffer.storage.toHexString())
        }
    }

    @Test
    fun secureEntries() = forEachCase("secure-buffer", "entries") { case ->
        val source = ReplaySource(case)
        val submitted = mutableListOf<AleaSecureBuffer>()
        val submissions = mutableListOf<String>()
        val events = mutableListOf<String>()
        val (minimum, maximum) = case.getJSONArray("length").ints()
        val target = SecureTarget(minimum..maximum) { buffer ->
            submitted += buffer
            submissions += buffer.withBytes { it.toHexString() }
        }
        val session = KeyboardSession(parseConfig(case.getJSONObject("config")), target, source)
        session.onEvent = { events += it.description }

        case.getJSONArray("presses").strings().forEach { session.press(session.state.rows.key(it)) }
        session.wipe()

        assertEquals(case.getJSONArray("submissions").strings(), submissions)
        assertEquals(case.getJSONArray("events").strings(), events)
        assertEquals(0, source.remaining)
        submitted.forEach { buffer -> assertEquals(0, buffer.storage.count { it != 0.toByte() }) }
    }

    @Test
    fun touchGuard() = forEachCase("touch-guard") { case ->
        val guard = TouchGuard()
        for (step in case.getJSONArray("steps").objects()) {
            val pointer = step.getInt("pointer")
            val key = if (step.isNull("key")) null else makeKey(step.getString("key"))
            when (val action = step.getString("action")) {
                "down" -> assertEquals(step.getBoolean("expected"), guard.touchDown(pointer, checkNotNull(key)))
                "up" -> assertEquals(step.getBoolean("expected"), guard.touchUp(pointer, key))
                "hold" -> assertEquals(step.getBoolean("expected"), guard.touchHeld(pointer, key))
                "cancel" -> guard.touchCancelled(pointer)
                else -> error(action)
            }
        }
    }

    @Test
    fun fieldDelete() = forEachCase("field-delete") { case ->
        val text = case.getString("text")
        val (start, end) = case.getJSONArray("selection").ints()
        assertEquals(case.getString("expected"), text.removeRange(deletionStart(text, start, end), end))
    }

    private fun runStateMachine(file: String) = forEachCase(file) { case ->
        val source = ReplaySource(case)
        val config = parseConfig(case.getJSONObject("config"))
        val machine = KeyboardStateMachine(config, LayoutSpec.layout(config.layout), Shuffler(source))
        assertState(case.getJSONObject("initialState"), machine.state)
        case.getJSONArray("steps").objects().forEachIndexed { index, step ->
            val effects = machine.handle(parseEvent(step.getJSONObject("event"), machine.state))
            val expected = step.getJSONArray("effects").objects().map(::parseEffect)
            assertEquals("Effects of step $index", expected, effects)
            assertState(step.getJSONObject("state"), machine.state)
        }
        assertEquals(case.getInt("unusedBytes"), source.remaining)
    }

    private fun assertState(expected: JSONObject, state: KeyboardState) {
        assertEquals(expected.getString("page"), state.page.name.lowercase())
        assertEquals(expected.getString("shift"), state.shift.name.lowercase())
        val rows = expected.getJSONArray("rows")
        assertEquals(List(rows.length()) { rows.getJSONArray(it).strings() }, state.rows.map { row -> row.keys.map { it.id } })
        assertEquals(
            expected.getJSONArray("fixedRows").ints(),
            state.rows.indices.filter { state.rows[it].hasFixedKeys },
        )
        assertEquals(expected.getInt("maximumRowCount"), state.maximumRowCount)
        assertEquals(expected.optBoolean("hasTopBar"), state.hasTopBar)
    }

    private fun forEachCase(file: String, list: String = "cases", name: String = "name", run: (JSONObject) -> Unit) {
        val cases = readTestResource("$file.json").getJSONArray(list).objects()
        check(cases.isNotEmpty())
        for (case in cases) {
            try {
                run(case)
            } catch (error: Throwable) {
                throw AssertionError("$file.json, \"${case.getString(name)}\": ${error.message}", error)
            }
        }
    }

    private fun parseConfig(json: JSONObject) = AleaConfig(
        profile = enumOf(json.getString("profile")),
        layout = enumOf(json.getString("layout")),
        shuffle = enumOf(json.getString("shuffle")),
        shuffleModifierKeys = json.getBoolean("shuffleModifierKeys"),
        showSpaceKey = json.getBoolean("showSpaceKey"),
        shuffleSpace = json.getBoolean("shuffleSpace"),
        showNewlineKey = json.getBoolean("showNewlineKey"),
        showReshuffleKey = json.getBoolean("showReshuffleKey"),
        actionKey = enumOf(json.getString("actionKey")),
        reshuffleKeyPosition = enumOf(json.optString("reshuffleKeyPosition", "inline")),
    )

    private fun parseEvent(json: JSONObject, state: KeyboardState): KeyboardEvent =
        when (val type = json.getString("type")) {
            "show" -> KeyboardEvent.Show
            "keyPressed" -> KeyboardEvent.KeyPressed(state.rows.key(json.getString("key")))
            "shift" -> KeyboardEvent.Shift
            "pageSwitch" -> KeyboardEvent.PageSwitch(enumOf(json.getString("page")))
            "delete" -> KeyboardEvent.Delete
            "confirm" -> KeyboardEvent.Confirm
            "inputAccepted" -> KeyboardEvent.InputAccepted
            "reshuffleRequested" -> KeyboardEvent.ReshuffleRequested
            else -> error(type)
        }

    private fun parseEffect(json: JSONObject): KeyboardEffect = when (val type = json.getString("type")) {
        "deliverBytes" -> KeyboardEffect.DeliverBytes(json.getString("bytes").hexToByteArray().asList())
        "deleteLast" -> KeyboardEffect.DeleteLast
        "reshuffle" -> KeyboardEffect.Reshuffle
        "submit" -> KeyboardEffect.Submit
        "send" -> KeyboardEffect.Send
        else -> error(type)
    }

    private val AleaEvent.description: String
        get() = when (this) {
            is AleaEvent.InputChanged -> "inputChanged:$length"
            AleaEvent.Reshuffled -> "reshuffled"
            AleaEvent.Confirmed -> "confirmed"
            AleaEvent.SendRequested -> "sendRequested"
        }

    private fun makeKey(text: String): Key {
        if (text == "delete") {
            return Key(KeyRole.Delete, emptyList(), emptyList(), "", "", page = null, width = 1, isShufflable = false)
        }
        val value = text.encodeToByteArray().asList()
        return Key(KeyRole.Character, value, value, text, text, page = null, width = 1, isShufflable = true)
    }

    private class ReplaySource(case: JSONObject) : RandomSource {
        private val bytes = case.getString("randomBytes").hexToByteArray()
        private var used = 0
        val remaining: Int get() = bytes.size - used

        override fun nextByte(): Int = bytes[used++].toInt() and 0xFF
    }
}
