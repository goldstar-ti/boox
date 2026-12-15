package com.tifunction.xo.muxlauncher.settings

import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import com.charleskorn.kaml.YamlNamingStrategy

// Everything the three YAML files say, as typed values.
class Settings(
    val text: TextCatalogue,
    val launcher: LauncherConfig,
    val grid: GridConfig,
    val type: TypeConfig,
    val taxonomy: TaxonomyConfig,
)

object SettingsParser {
    // strictMode makes an unknown key an error. A key the classes do not know about means the
    // YAML and the Kotlin have drifted apart, and it is better to hear that at once.
    // The naming strategy maps a Kotlin name such as railWidthDp to the YAML key rail_width_dp.
    private val yaml = Yaml(
        configuration = YamlConfiguration(
            strictMode = true,
            yamlNamingStrategy = YamlNamingStrategy.SnakeCase,
        ),
    )

    // Takes the text of each file, not a path, so a test and the app can both call it.
    fun parse(textYaml: String, configYaml: String, typeYaml: String, taxonomyYaml: String): Settings {
        val text = yaml.decodeFromString(TextFile.serializer(), textYaml)
        val config = yaml.decodeFromString(ConfigFile.serializer(), configYaml)
        val type = yaml.decodeFromString(TypeFile.serializer(), typeYaml)
        val taxonomy = yaml.decodeFromString(TaxonomyFile.serializer(), taxonomyYaml)
        return Settings(
            text = TextCatalogue(text.launcher),
            launcher = config.launcher,
            grid = config.grid,
            type = type.type,
            taxonomy = taxonomy.taxonomy,
        )
    }
}
