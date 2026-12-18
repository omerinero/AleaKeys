package io.github.omerinero.aleakeys

import io.github.omerinero.aleakeys.internal.model.Key
import io.github.omerinero.aleakeys.internal.model.KeyRole
import io.github.omerinero.aleakeys.internal.model.KeyRow
import org.json.JSONArray
import org.json.JSONObject

/** Identifies a key as ADR 0003, section 4, defines. */
internal val Key.id: String
    get() = when (role) {
        KeyRole.Character -> value.text
        KeyRole.PageSwitch -> "page:" + checkNotNull(page).name.lowercase()
        else -> role.name.lowercase()
    }

internal fun List<KeyRow>.key(id: String): Key = flatMap { it.keys }.single { it.id == id }

internal val List<Byte>.text: String get() = toByteArray().decodeToString()

internal val List<Byte>.hex: String get() = toByteArray().toHexString()

/** Reads a file of `test-resources/`. */
internal fun readTestResource(path: String): JSONObject =
    JSONObject(checkNotNull(JSONObject::class.java.classLoader!!.getResource(path)) { path }.readText())

internal fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

internal fun JSONArray.strings(): List<String> = List(length()) { getString(it) }

internal fun JSONArray.ints(): List<Int> = List(length()) { getInt(it) }

/** Names in the test resources start with a lowercase letter. */
internal inline fun <reified T : Enum<T>> enumOf(name: String): T =
    enumValues<T>().single { it.name.equals(name, ignoreCase = true) }
