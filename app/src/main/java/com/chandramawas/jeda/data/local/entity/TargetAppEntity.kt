package com.chandramawas.jeda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "target_apps")
data class TargetAppEntity(
    @PrimaryKey
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "app_label")
    val appLabel: String,
    @ColumnInfo(name = "is_monitored")
    val isMonitored: Boolean = true,
    @ColumnInfo(name = "is_default")
    val isDefault: Boolean = false,
) {
    companion object {
        val DEFAULT_APPS: List<TargetAppEntity> = listOf(
            TargetAppEntity(
                packageName = "com.zhiliaoapp.musically",
                appLabel = "TikTok",
                isMonitored = true,
                isDefault = true,
            ),
            TargetAppEntity(
                packageName = "com.ss.android.ugc.trill",
                appLabel = "TikTok (Asia)",
                isMonitored = true,
                isDefault = true,
            ),
            TargetAppEntity(
                packageName = "com.instagram.android",
                appLabel = "Instagram",
                isMonitored = true,
                isDefault = true,
            ),
            TargetAppEntity(
                packageName = "com.twitter.android",
                appLabel = "X",
                isMonitored = true,
                isDefault = true,
            ),
            TargetAppEntity(
                packageName = "com.google.android.youtube",
                appLabel = "YouTube",
                isMonitored = true,
                isDefault = true,
            ),
        )
    }
}
