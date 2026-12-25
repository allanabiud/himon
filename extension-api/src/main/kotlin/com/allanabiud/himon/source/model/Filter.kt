package com.allanabiud.himon.source.model

/**
 * Narrows down a search. Himon shows it and writes the user's choice to it.
 *
 * Extend one of these to keep what the choice stands for, like the ids of the [Choice.options].
 */
sealed class Filter(val name: String) {

    open class Text(name: String) : Filter(name) {
        var text: String = ""
    }

    open class Toggle(name: String, var isOn: Boolean = false) : Filter(name)

    /** Can be included, excluded or ignored. */
    open class TriState(name: String, var state: State = State.IGNORED) : Filter(name) {
        enum class State { IGNORED, INCLUDED, EXCLUDED }
    }

    open class Choice(name: String, val options: List<String>, var selected: Int = 0) : Filter(name)

    open class Sort(name: String, val options: List<String>, var selected: Int = 0, var isAscending: Boolean = true) :
        Filter(name)

    open class Group(name: String, val filters: List<Filter>) : Filter(name)
}
