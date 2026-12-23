package com.tifunction.xo.muxlauncher.settings

import kotlinx.serialization.Serializable

// text.yaml holds hundreds of short strings in named sections. Writing one Kotlin
// property for each would be long and would have to be kept in step by hand, so the
// strings stay in a map and are looked up by section and key.
@Serializable
data class TextFile(
    val launcher: Map<String, Map<String, String>>,
)

class TextCatalogue(private val sections: Map<String, Map<String, String>>) {

    /**
     * Returns the string for [section] and [key], with each {name} in it replaced from [values].
     * A missing key, or a {name} left without a value, throws. A wrong key is a bug in the
     * code, and a blank label on the e-ink screen would hide it.
     */
    fun get(section: String, key: String, values: Map<String, String> = emptyMap()): String {
        val template = sections[section]?.get(key)
            ?: throw IllegalArgumentException("text.yaml has no string at launcher.$section.$key")
        return fillPlaceholders(template, values, "launcher.$section.$key")
    }

    /**
     * The string at [section] and [key] as written, with its {name} left in. For a template that
     * a function fills itself (status/IndicatorWords.kt), as it fills the same one more than once.
     */
    fun template(section: String, key: String): String =
        sections[section]?.get(key) ?: throw IllegalArgumentException("text.yaml has no string at launcher.$section.$key")

    fun sectionNames(): Set<String> = sections.keys

    fun keys(section: String): Set<String> = sections[section]?.keys ?: emptySet()
}

private val placeholder = Regex("""\{([a-z_0-9]+)\}""")

/**
 * Replaces each {name} in [template] with its value in [values]; a value no {name} asks for is
 * ignored. A {name} without a value throws, naming [where]. A top-level function, so the
 * indicators' words (status/IndicatorWords.kt) fill templates the same way text.yaml's do.
 */
fun fillPlaceholders(template: String, values: Map<String, String>, where: String = "a template"): String =
    placeholder.replace(template) { match ->
        values[match.groupValues[1]]
            ?: throw IllegalArgumentException("$where needs a value for {${match.groupValues[1]}}")
    }
