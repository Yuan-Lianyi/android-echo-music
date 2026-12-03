package com.example.android_echo_music.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.android_echo_music.data.db.entity.FavoriteEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class FavoriteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(favorite: FavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertIgnore(favorite: FavoriteEntity): Long

    @Query("DELETE FROM favorite WHERE mediaId = :mediaId")
    abstract suspend fun delete(mediaId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorite WHERE mediaId = :mediaId)")
    abstract fun observeIsFavorite(mediaId: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite WHERE mediaId = :mediaId)")
    abstract suspend fun isFavorite(mediaId: String): Boolean

    @Query("SELECT mediaId FROM favorite ORDER BY createdAt DESC")
    abstract fun observeFavoriteMediaIds(): Flow<List<String>>

    /** 收藏列表（含歌曲元数据），供「我的收藏」直接渲染。 */
    @Query("SELECT * FROM favorite ORDER BY createdAt DESC")
    abstract fun observeFavorites(): Flow<List<FavoriteEntity>>

    /**
     * 原子翻转收藏状态。
     *
     * 先尝试 IGNORE 插入：插入成功（返回有效 rowId）说明原本未收藏，翻转后为已收藏；
     * 插入被主键冲突忽略（返回 -1）说明已收藏，再执行删除。整个过程包在一个事务里，
     * 不存在「先查后写」之间被并发调用插入的窗口。
     */
    @Transaction
    open suspend fun toggle(favorite: FavoriteEntity) {
        val insertedRowId = insertIgnore(favorite)
        if (insertedRowId == -1L) {
            delete(favorite.mediaId)
        }
    }
}