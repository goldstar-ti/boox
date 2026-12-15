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
        val filled = placeholder.replace(template) { match ->
            values[match.groupValues[1]]
                ?: throw IllegalArgumentException("launcher.$section.$key needs a value for {${match.groupValues[1]}}")
        }
        return filled
    }

    fun sectionNames(): Set<String> = sections.keys

    fun keys(section: String): Set<String> = sections[section]?.keys ?: emptySet()

    private companion object {
        val placeholder = Regex("""\{([a-z_0-9]+)\}""")
    }
}
