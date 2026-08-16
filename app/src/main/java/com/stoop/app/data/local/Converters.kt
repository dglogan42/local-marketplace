package com.stoop.app.data.local

import androidx.room.TypeConverter
import com.stoop.app.domain.Category
import com.stoop.app.domain.Condition
import com.stoop.app.domain.Neighborhood

class Converters {
    @TypeConverter
    fun categoryToString(value: Category): String = value.name

    @TypeConverter
    fun categoryFromString(value: String): Category = Category.valueOf(value)

    @TypeConverter
    fun conditionToString(value: Condition): String = value.name

    @TypeConverter
    fun conditionFromString(value: String): Condition = Condition.valueOf(value)

    @TypeConverter
    fun neighborhoodToString(value: Neighborhood): String = value.name

    @TypeConverter
    fun neighborhoodFromString(value: String): Neighborhood = Neighborhood.valueOf(value)
}
