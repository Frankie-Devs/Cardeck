// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CardeckDao {

    @Query("SELECT * FROM card_groups ORDER BY sortOrder ASC, createdAt ASC")
    fun observeGroups(): Flow<List<CardGroupEntity>>

    @Query("SELECT COUNT(*) FROM card_groups")
    suspend fun getGroupCount(): Int

    @Query("SELECT COUNT(*) FROM card_groups WHERE id != -1")
    suspend fun getNormalGroupCount(): Int

    @Query("SELECT * FROM card_groups ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getGroupsSnapshot(): List<CardGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: CardGroupEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGroupIfAbsent(group: CardGroupEntity): Long

    @Update
    suspend fun updateGroup(group: CardGroupEntity)

    @Query("UPDATE card_groups SET sortOrder = :sortOrder WHERE id = :groupId")
    suspend fun updateGroupSortOrder(groupId: Long, sortOrder: Int)

    @Delete
    suspend fun deleteGroup(group: CardGroupEntity)

    @Query("SELECT * FROM business_cards ORDER BY isFavorite DESC, updatedAt DESC, createdAt DESC")
    fun observeAllCards(): Flow<List<BusinessCardEntity>>

    @Query("SELECT * FROM business_cards ORDER BY isFavorite DESC, updatedAt DESC, createdAt DESC")
    suspend fun getAllCardsSnapshot(): List<BusinessCardEntity>

    @Query("SELECT * FROM business_cards WHERE cardUid = :cardUid LIMIT 1")
    suspend fun getCardByUid(cardUid: String): BusinessCardEntity?

    @Query("SELECT * FROM business_cards WHERE groupId = :groupId ORDER BY isFavorite DESC, updatedAt DESC, createdAt DESC")
    fun observeCardsByGroup(groupId: Long): Flow<List<BusinessCardEntity>>

    @Query("SELECT * FROM business_cards WHERE id = :id LIMIT 1")
    suspend fun getCardById(id: Long): BusinessCardEntity?

    @Query("UPDATE business_cards SET groupId = :toGroupId, updatedAt = :updatedAt WHERE groupId = :fromGroupId")
    suspend fun moveCardsToGroup(
        fromGroupId: Long,
        toGroupId: Long,
        updatedAt: Long = System.currentTimeMillis()
    ): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: BusinessCardEntity): Long

    @Update
    suspend fun updateCard(card: BusinessCardEntity)

    @Delete
    suspend fun deleteCard(card: BusinessCardEntity)
}
