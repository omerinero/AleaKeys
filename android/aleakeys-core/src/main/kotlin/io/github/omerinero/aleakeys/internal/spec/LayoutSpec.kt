package io.github.omerinero.aleakeys.internal.spec

import io.github.omerinero.aleakeys.AleaLayout
import io.github.omerinero.aleakeys.internal.model.Key
import io.github.omerinero.aleakeys.internal.model.KeyRole
import io.github.omerinero.aleakeys.internal.model.Layout
import io.github.omerinero.aleakeys.internal.model.Page
import io.github.omerinero.aleakeys.internal.model.PageId
import org.json.JSONArray
import org.json.JSONObject

/** Reads the layouts in `layouts/`, which are packaged with the library. */
internal object LayoutSpec {
    private val numeric by lazy { load("numeric") }
    private val alphanumericLatin by lazy { load("alphanumeric-latin") }

    fun layout(layout: AleaLayout): Layout = when (layout) {
        AleaLayout.Numeric -> numeric
        AleaLayout.Alphanumeric -> alphanumericLatin
    }

    fun parse(text: String): Layout {
        val json = JSONObject(text)
        return Layout(
            id = json.getString("id"),
            pages = json.getJSONArray("pages").map { page ->
                Page(
                    id = pageId(page.getString("id")),
                    columns = page.getInt("columns"),
                    rows = page.getJSONArray("rows").let { rows ->
                        List(rows.length()) { row -> rows.getJSONArray(row).map(::parseKey) }
                    },
                )
            },
        )
    }

    private fun load(name: String): Layout {
        // An absolute path, because apps that minify their code move this class to another package.
        val path = "/io/github/omerinero/aleakeys/internal/spec/$name.json"
        val stream = checkNotNull(LayoutSpec::class.java.getResourceAsStream(path)) { "Missing layout $name" }
        return parse(stream.use { it.readBytes().decodeToString() })
    }

    private fun parseKey(json: JSONObject): Key {
        val value = json.optString("value")
        val display = json.optString("display")
        return Key(
            role = KeyRole.entries.first { it.name.equals(json.getString("role"), ignoreCase = true) },
            value = value.encodeToByteArray().asList(),
            shiftedValue = json.optString("shiftedValue", value).encodeToByteArray().asList(),
            display = display,
            shiftedDisplay = json.optString("shiftedDisplay", display),
            page = if (json.has("page")) pageId(json.getString("page")) else null,
            width = json.optInt("width", 1),
            isShufflable = json.getBoolean("shufflable"),
        )
    }

    private fun pageId(name: String): PageId = PageId.entries.first { it.name.equals(name, ignoreCase = true) }

    private fun <T> JSONArray.map(transform: (JSONObject) -> T): List<T> =
        List(length()) { transform(getJSONObject(it)) }
}
