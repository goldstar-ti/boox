package com.tifunction.xo.muxlauncher.ui

/**
 * [text] in capitals, for the type roles that are drawn in them, with the name "μx" left as it
 * is written. The capital of the Greek letter mu looks like a Latin M, so uppercase() alone
 * turns the name into "MX".
 */
fun inCapitals(text: String): String = text.split(MUX_NAME).joinToString(MUX_NAME) { it.uppercase() }

private const val MUX_NAME = "μx"
