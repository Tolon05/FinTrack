package com.fintrack.data.local.converter

import androidx.room.TypeConverter
import com.fintrack.domain.model.TransactionType

class Converters {
    @TypeConverter fun fromType(type: TransactionType): String = type.name
    @TypeConverter fun toType(value: String): TransactionType = TransactionType.valueOf(value)
}
