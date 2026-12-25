package com.allanabiud.himon.domain.series.model

import com.allanabiud.himon.source.model.CreatorRole
import kotlinx.serialization.Serializable

@Serializable
data class Creator(val name: String, val role: CreatorRole) {

    companion object {
        /** Reads the names of a field that lists several, as metadata files and older backups have. */
        fun parse(names: String?, role: CreatorRole): List<Creator> = names.orEmpty()
            .split(',', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .map { Creator(it, role) }
    }
}

fun List<Creator>.names(role: CreatorRole): List<String> = filter { it.role == role }.map { it.name }
