package com.candidroll.app.data.local

import androidx.room.TypeConverter
import com.candidroll.app.data.model.FilmStock
import com.candidroll.app.data.model.PrintFrameStyle
import com.candidroll.app.data.model.RollStatus

class Converters {
    @TypeConverter
    fun fromFilmStock(stock: FilmStock): String = stock.name

    @TypeConverter
    fun toFilmStock(value: String): FilmStock = FilmStock.fromStoredName(value)

    @TypeConverter
    fun fromRollStatus(status: RollStatus): String = status.name

    @TypeConverter
    fun toRollStatus(value: String): RollStatus =
        RollStatus.entries.firstOrNull { it.name == value } ?: RollStatus.ACTIVE

    @TypeConverter
    fun fromPrintFrameStyle(style: PrintFrameStyle): String = style.name

    @TypeConverter
    fun toPrintFrameStyle(value: String): PrintFrameStyle =
        PrintFrameStyle.entries.firstOrNull { it.name == value } ?: PrintFrameStyle.NONE
}
