// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "card_groups")
data class CardGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconKey: String = "work",
    val accentColorHex: String = "#14B8A6",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isUncategorized: Boolean
        get() = id == UNCATEGORIZED_ID

    companion object {
        const val UNCATEGORIZED_ID: Long = -1L
        const val UNCATEGORIZED_ICON_KEY: String = "uncategorized"

        fun uncategorized(): CardGroupEntity = CardGroupEntity(
            id = UNCATEGORIZED_ID,
            name = "Sin carpeta",
            iconKey = UNCATEGORIZED_ICON_KEY,
            accentColorHex = "#64748B",
            sortOrder = Int.MIN_VALUE,
            createdAt = 0L
        )
    }
}
