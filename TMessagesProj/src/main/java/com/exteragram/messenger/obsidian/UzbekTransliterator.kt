package com.exteragram.messenger.obsidian

object UzbekTransliterator {
    fun isCyrillic(text: String): Boolean {
        var cyr = 0
        var lat = 0
        for (ch in text) {
            if (ch in '\u0400'..'\u04FF') cyr++
            else if (ch in 'A'..'Z' || ch in 'a'..'z') lat++
        }
        return cyr > lat
    }

    fun toggle(text: String): String {
        return if (isCyrillic(text)) cyrillicToLatin(text) else latinToCyrillic(text)
    }

    fun cyrillicToLatin(text: String): String {
        val sb = StringBuilder(text.length + 16)
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            val nextIsUpper = i + 1 < text.length && text[i + 1].isUpperCase()
            val mapped = when (ch) {
                'А' -> "A"; 'а' -> "a"
                'Б' -> "B"; 'б' -> "b"
                'В' -> "V"; 'в' -> "v"
                'Г' -> "G"; 'г' -> "g"
                'Д' -> "D"; 'д' -> "d"
                'Е' -> {
                    val prev = if (i > 0) text[i - 1] else ' '
                    val atWordStart = !prev.isLetter() || prev in "АЕЁИОУЫЭЮЯаеёиоуыэюяЪЬъь"
                    if (atWordStart) (if (nextIsUpper) "YE" else "Ye") else "E"
                }
                'е' -> {
                    val prev = if (i > 0) text[i - 1] else ' '
                    val atWordStart = !prev.isLetter() || prev in "АЕЁИОУЫЭЮЯаеёиоуыэюяЪЬъь"
                    if (atWordStart) "ye" else "e"
                }
                'Ё' -> if (nextIsUpper) "YO" else "Yo"
                'ё' -> "yo"
                'Ж' -> "J"; 'ж' -> "j"
                'З' -> "Z"; 'з' -> "z"
                'И' -> "I"; 'и' -> "i"
                'Й' -> "Y"; 'й' -> "y"
                'К' -> "K"; 'к' -> "k"
                'Л' -> "L"; 'л' -> "l"
                'М' -> "M"; 'м' -> "m"
                'Н' -> "N"; 'н' -> "n"
                'О' -> "O"; 'о' -> "o"
                'П' -> "P"; 'п' -> "p"
                'Р' -> "R"; 'р' -> "r"
                'С' -> "S"; 'с' -> "s"
                'Т' -> "T"; 'т' -> "t"
                'У' -> "U"; 'у' -> "u"
                'Ф' -> "F"; 'ф' -> "f"
                'Х' -> "X"; 'х' -> "x"
                'Ц' -> {
                    val prev = if (i > 0) text[i - 1] else ' '
                    if (prev.isLetter() && prev !in "АЕЁИОУЫЭЮЯаеёиоуыэюяЪЬъь") (if (nextIsUpper) "TS" else "Ts") else "S"
                }
                'ц' -> {
                    val prev = if (i > 0) text[i - 1] else ' '
                    if (prev.isLetter() && prev !in "АЕЁИОУЫЭЮЯаеёиоуыэюяЪЬъь") "ts" else "s"
                }
                'Ч' -> if (nextIsUpper) "CH" else "Ch"
                'ч' -> "ch"
                'Ш' -> if (nextIsUpper) "SH" else "Sh"
                'ш' -> "sh"
                'Щ' -> if (nextIsUpper) "SH" else "Sh"
                'щ' -> "sh"
                'Ъ', 'ъ' -> "ʼ"
                'Ы' -> "I"; 'ы' -> "i"
                'Ь', 'ь' -> ""
                'Э' -> "E"; 'э' -> "e"
                'Ю' -> if (nextIsUpper) "YU" else "Yu"
                'ю' -> "yu"
                'Я' -> if (nextIsUpper) "YA" else "Ya"
                'я' -> "ya"
                'Ў' -> "Oʻ"; 'ў' -> "oʻ"
                'Қ' -> "Q"; 'қ' -> "q"
                'Ғ' -> "Gʻ"; 'ғ' -> "gʻ"
                'Ҳ' -> "H"; 'ҳ' -> "h"
                else -> ch.toString()
            }
            sb.append(mapped)
            i++
        }
        return sb.toString()
    }

    fun latinToCyrillic(text: String): String {
        val normalized = text
            .replace("O'", "Ў").replace("o'", "ў")
            .replace("O‘", "Ў").replace("o‘", "ў")
            .replace("Oʻ", "Ў").replace("oʻ", "ў")
            .replace("O`", "Ў").replace("o`", "ў")
            .replace("G'", "Ғ").replace("g'", "ғ")
            .replace("G‘", "Ғ").replace("g‘", "ғ")
            .replace("Gʻ", "Ғ").replace("gʻ", "ғ")
            .replace("G`", "Ғ").replace("g`", "ғ")
        val sb = StringBuilder(normalized.length)
        var i = 0
        while (i < normalized.length) {
            val ch = normalized[i]
            val next = if (i + 1 < normalized.length) normalized[i + 1] else '\u0000'
            val pair = "$ch$next"
            val digraph = when (pair) {
                "SH", "Sh" -> "Ш"; "sh" -> "ш"
                "CH", "Ch" -> "Ч"; "ch" -> "ч"
                "YO", "Yo" -> "Ё"; "yo" -> "ё"
                "YU", "Yu" -> "Ю"; "yu" -> "ю"
                "YA", "Ya" -> "Я"; "ya" -> "я"
                "YE", "Ye" -> "Е"; "ye" -> "е"
                "TS", "Ts" -> "Ц"; "ts" -> "ц"
                else -> null
            }
            if (digraph != null) {
                sb.append(digraph)
                i += 2
                continue
            }
            val mapped = when (ch) {
                'A' -> "А"; 'a' -> "а"
                'B' -> "Б"; 'b' -> "б"
                'D' -> "Д"; 'd' -> "д"
                'E' -> {
                    val prev = if (i > 0) normalized[i - 1] else ' '
                    if (!prev.isLetter()) "Э" else "Е"
                }
                'e' -> {
                    val prev = if (i > 0) normalized[i - 1] else ' '
                    if (!prev.isLetter()) "э" else "е"
                }
                'F' -> "Ф"; 'f' -> "ф"
                'G' -> "Г"; 'g' -> "г"
                'H' -> "Ҳ"; 'h' -> "ҳ"
                'I' -> "И"; 'i' -> "и"
                'J' -> "Ж"; 'j' -> "ж"
                'K' -> "К"; 'k' -> "к"
                'L' -> "Л"; 'l' -> "л"
                'M' -> "М"; 'm' -> "м"
                'N' -> "Н"; 'n' -> "н"
                'O' -> "О"; 'o' -> "о"
                'P' -> "П"; 'p' -> "п"
                'Q' -> "Қ"; 'q' -> "қ"
                'R' -> "Р"; 'r' -> "р"
                'S' -> "С"; 's' -> "с"
                'T' -> "Т"; 't' -> "т"
                'U' -> "У"; 'u' -> "у"
                'V' -> "В"; 'v' -> "в"
                'X' -> "Х"; 'x' -> "х"
                'Y' -> "Й"; 'y' -> "й"
                'Z' -> "З"; 'z' -> "з"
                '\'', 'ʼ', '‘', '’', '`' -> "ъ"
                else -> ch.toString()
            }
            sb.append(mapped)
            i++
        }
        return sb.toString()
    }
}