package io.github.omerinero.aleakeys.internal

/** Marks implementation details shared between the AleaKeys modules. Not for use by apps. */
@RequiresOptIn(message = "Internal to AleaKeys. It may change without notice.")
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY)
public annotation class InternalAleaKeysApi
