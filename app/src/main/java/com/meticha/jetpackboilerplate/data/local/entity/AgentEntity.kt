package com.meticha.jetpackboilerplate.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "agents")
data class AgentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String? = null,
    val color: Long? = null,
    val systemPrompt: String,
    val greeting: String? = null,
    val style: String = "socratic",
    val isPreset: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
