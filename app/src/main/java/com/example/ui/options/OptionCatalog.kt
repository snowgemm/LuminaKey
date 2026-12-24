package com.example.ui.options

import com.example.ui.SettingsGroup

internal object OptionCatalog {
    val all: List<Option> = photoOptions + colorOptions + keyOptions + textOptions + touchOptions +
        typingOptions + layoutOptions + correctionOptions + clipboardOptions + toolbarOptions + privacyOptions

    fun of(group: SettingsGroup): List<Option> = all.filter { it.place.group == group }
    fun of(tab: EditorTab): List<Option> = all.filter { it.place.tab == tab }
    fun byId(id: String): Option = all.first { it.id == id }
}

internal fun List<Option>.anyChanged(now: Choices): Boolean = any { it.changed(now) }

internal fun List<Option>.resetAll(now: Choices): Choices = fold(now) { state, option -> option.reset(state) }
