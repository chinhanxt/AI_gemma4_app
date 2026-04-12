package com.meticha.jetpackboilerplate.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.meticha.jetpackboilerplate.data.local.entity.AgentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AgentDao {
    @Query("SELECT * FROM agents ORDER BY isPreset DESC, createdAt ASC")
    fun getAllAgents(): Flow<List<AgentEntity>>

    @Query("SELECT * FROM agents WHERE id = :id")
    suspend fun getAgentById(id: Long): AgentEntity?

    @Insert
    suspend fun insert(agent: AgentEntity): Long

    @Update
    suspend fun update(agent: AgentEntity)

    @Query("DELETE FROM agents WHERE id = :id AND isPreset = 0")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM agents WHERE isPreset = 1")
    suspend fun countPresets(): Int
}
