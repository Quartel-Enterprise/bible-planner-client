package com.quare.bibleplanner.windows.bridge.samplereading

import java.util.prefs.AbstractPreferences
import java.util.prefs.Preferences
import java.util.prefs.PreferencesFactory

// Why: Java keeps its preferences in the registry, whatever APPDATA says, so the run would share the person's own.
internal class InMemoryPreferencesFactory : PreferencesFactory {
    private val root = InMemoryPreferences(
        parent = null,
        name = "",
    )

    override fun systemRoot(): Preferences = root

    override fun userRoot(): Preferences = root
}

private class InMemoryPreferences(
    parent: AbstractPreferences?,
    name: String,
) : AbstractPreferences(parent, name) {
    private val values = mutableMapOf<String, String>()
    private val children = mutableMapOf<String, InMemoryPreferences>()

    override fun putSpi(
        key: String,
        value: String,
    ) {
        values[key] = value
    }

    override fun getSpi(key: String): String? = values[key]

    override fun removeSpi(key: String) {
        values.remove(key)
    }

    override fun removeNodeSpi() {
        values.clear()
    }

    override fun keysSpi(): Array<String> = values.keys.toTypedArray()

    override fun childrenNamesSpi(): Array<String> = children.keys.toTypedArray()

    override fun childSpi(name: String): AbstractPreferences = children.getOrPut(name) {
        InMemoryPreferences(
            parent = this,
            name = name,
        )
    }

    // Why: there is nothing to write them to.
    override fun syncSpi() {
    }

    override fun flushSpi() {
    }
}
