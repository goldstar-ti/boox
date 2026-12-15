package com.tifunction.xo.muxlauncher.settings

import android.content.Context

// The YAML files are packaged into the app as assets (see app/build.gradle.kts), straight
// from design/launcher/yaml, so there is one copy of each file in the repo.
fun loadSettings(context: Context): Settings {
    fun read(name: String): String =
        context.assets.open(name).bufferedReader().use { it.readText() }

    return SettingsParser.parse(
        textYaml = read("text.yaml"),
        configYaml = read("config.yaml"),
        typeYaml = read("type.yaml"),
        taxonomyYaml = read("taxonomy.yaml"),
    )
}
