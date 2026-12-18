package com.example.colorfinder

/** Ближайшее русское название цвета по расстоянию в RGB (с весами под восприятие). */
object ColorNames {

    private val palette: List<Pair<String, Int>> = listOf(
        "Чёрный" to 0x000000,
        "Тёмно-серый" to 0x4D4D4D,
        "Серый" to 0x808080,
        "Светло-серый" to 0xBFBFBF,
        "Белый" to 0xFFFFFF,
        "Красный" to 0xE02020,
        "Тёмно-красный" to 0x8B0000,
        "Бордовый" to 0x6D1A2B,
        "Розовый" to 0xFF9EB5,
        "Ярко-розовый" to 0xFF2E93,
        "Малиновый" to 0xC2185B,
        "Оранжевый" to 0xFF8C00,
        "Светло-оранжевый" to 0xFFB366,
        "Персиковый" to 0xFFCBA4,
        "Коричневый" to 0x5C3A1E,
        "Светло-коричневый" to 0x84673B,
        "Бежевый" to 0xE0C9A6,
        "Песочный" to 0xC2A878,
        "Жёлтый" to 0xF2D600,
        "Светло-жёлтый" to 0xFFF3A0,
        "Золотой" to 0xD4A017,
        "Оливковый" to 0x808000,
        "Лаймовый" to 0xA4DE02,
        "Светло-зелёный" to 0x90EE90,
        "Зелёный" to 0x2E9E3E,
        "Тёмно-зелёный" to 0x0B5D1E,
        "Изумрудный" to 0x008A6E,
        "Бирюзовый" to 0x30D5C8,
        "Голубой" to 0x7EC8E3,
        "Небесно-голубой" to 0x87CEEB,
        "Синий" to 0x1E5AD8,
        "Тёмно-синий" to 0x0A1F66,
        "Васильковый" to 0x6495ED,
        "Индиго" to 0x4B0082,
        "Фиолетовый" to 0x7B2CBF,
        "Сиреневый" to 0xC8A2E0,
        "Лавандовый" to 0xB8A9E8,
        "Пурпурный" to 0xA0239A,
        "Хаки" to 0x8A8460,
        "Серо-голубой" to 0x6A8CA0,
        "Терракотовый" to 0xB5543A,
        "Кремовый" to 0xFFF2D0,
    )

    fun nameFor(rgb: Int): String {
        val r = (rgb shr 16) and 0xFF
        val g = (rgb shr 8) and 0xFF
        val b = rgb and 0xFF
        var best = palette[0].first
        var bestDist = Double.MAX_VALUE
        for ((name, c) in palette) {
            val dr = r - ((c shr 16) and 0xFF)
            val dg = g - ((c shr 8) and 0xFF)
            val db = b - (c and 0xFF)
            val mean = (r + ((c shr 16) and 0xFF)) / 2.0
            // "redmean" — недорогая аппроксимация восприятия цвета
            val d = (2 + mean / 256) * dr * dr + 4.0 * dg * dg + (2 + (255 - mean) / 256) * db * db
            if (d < bestDist) {
                bestDist = d
                best = name
            }
        }
        return best
    }
}
