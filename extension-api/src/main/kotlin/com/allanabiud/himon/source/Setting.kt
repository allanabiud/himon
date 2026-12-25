package com.allanabiud.himon.source

/**
 * Something the user can set. Himon shows it, and saves its value under [key] in the [SettingsStore].
 */
sealed class Setting(val key: String, val title: String) {

    /** Shown under the title, or a description of the current value if null. */
    var summary: String? = null

    /**
     * @param isSecret hides what's typed, and leaves it out of backups unless the user includes sensitive settings.
     */
    class Text(key: String, title: String, val isSecret: Boolean = false) : Setting(key, title) {

        /** Shown while there is no value, like an example. */
        var placeholder: String = ""
    }

    class Toggle(key: String, title: String, val default: Boolean) : Setting(key, title)

    /**
     * @param options the text to show for each value that can be saved.
     */
    class Choice(key: String, title: String, val options: Map<String, String>, val default: String) :
        Setting(key, title)
}
