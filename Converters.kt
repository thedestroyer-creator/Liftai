package com.liftai.workout.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromEquipmentType(value: EquipmentType): String = value.name

    @TypeConverter
    fun toEquipmentType(value: String): EquipmentType =
        runCatching { EquipmentType.valueOf(value) }.getOrDefault(EquipmentType.BARBELL)
}
