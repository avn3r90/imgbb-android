package com.antigravity.imgbbuploader.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.antigravity.imgbbuploader.data.model.UploadedImage
import kotlinx.coroutines.flow.Flow

@Dao
interface ImageDao {
    @Query("SELECT * FROM uploaded_images ORDER BY uploadTimestamp DESC")
    fun getAllImages(): Flow<List<UploadedImage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImages(images: List<UploadedImage>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImage(image: UploadedImage): Long

    @Delete
    suspend fun deleteImage(image: UploadedImage)

    @Query("DELETE FROM uploaded_images WHERE id IN (:ids)")
    suspend fun deleteImagesByIds(ids: List<Long>)

    @Query("DELETE FROM uploaded_images")
    suspend fun clearAll()
}
