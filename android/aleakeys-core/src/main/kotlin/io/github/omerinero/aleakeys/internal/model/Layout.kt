package io.github.omerinero.aleakeys.internal.model

/** A layout as declared in `layouts/`. Its first page is the initial one. */
internal data class Layout(val id: String, val pages: List<Page>)
