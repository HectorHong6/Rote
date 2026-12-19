package com.rote.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {

    @Query("SELECT * FROM entries WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): Entry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: Entry)

    @Query("DELETE FROM entries WHERE date = :date")
    suspend fun deleteByDate(date: String)

    @Query("SELECT date FROM entries WHERE TRIM(content) != ''")
    fun observeDatesWithContent(): Flow<List<String>>
}
