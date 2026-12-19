package com.exteragram.messenger.obsidian

object UzbekTransliterator {

    private const val CYR_VOWELS = "АЕЁИОУЎЫЭЮЯаеёиоуўыэюя"
    private const val CYR_VOWELS_AND_SIGNS = "АЕЁИОУЎЫЭЮЯаеёиоуўыэюяЪЬъь"
    private const val LAT_VOWELS = "AaEeIiOoUuЎў"
    private const val APOSTROPHES = "'ʼʻ‘’`′"

    private val O_UPPER_REGEX = Regex("O[$APOSTROPHES]")
    private val O_LOWER_REGEX = Regex("o[$APOSTROPHES]")
    private val G_UPPER_REGEX = Regex("G[$APOSTROPHES]")
    private val G_LOWER_REGEX = Regex("g[$APOSTROPHES]")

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

    @JvmStatic
    fun applyMode(text: String, mode: Int): String {
        if (text.isEmpty() || mode == 0) return text
        return when (mode) {
            1 -> latinToCyrillic(text)
            2 -> cyrillicToLatin(text)
            3 -> toNewAlphabet(text)
            else -> text
        }
    }

    fun toNewAlphabet(text: String): String {
        var s = if (isCyrillic(text)) cyrillicToLatin(text) else text
        s = s.replace(O_UPPER_REGEX, "Ö")
            .replace(O_LOWER_REGEX, "ö")
            .replace(G_UPPER_REGEX, "Ğ")
            .replace(G_LOWER_REGEX, "ğ")
            .replace("SH", "Ş").replace("Sh", "Ş").replace("sh", "ş")
            .replace("CH", "Ç").replace("Ch", "Ç").replace("ch", "ç")
        return s
    }

    fun cyrillicToLatin(text: String): String {
        val sb = StringBuilder(text.length + 16)
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            val prev = if (i > 0) text[i - 1] else ' '
            val next = if (i + 1 < text.length) text[i + 1] else ' '
            val isAllCaps = next.isUpperCase() || (prev.isUpperCase() && !next.isLetter())
            val mapped = when (ch) {
                'А' -> "A"; 'а' -> "a"
                'Б' -> "B"; 'б' -> "b"
                'В' -> "V"; 'в' -> "v"
                'Г' -> "G"; 'г' -> "g"
                'Д' -> "D"; 'д' -> "d"
                'Е' -> {
                    val atWordStart = !prev.isLetter() || prev in CYR_VOWELS_AND_SIGNS
                    if (atWordStart) (if (isAllCaps) "YE" else "Ye") else "E"
                }
                'е' -> {
                    val atWordStart = !prev.isLetter() || prev in CYR_VOWELS_AND_SIGNS
                    if (atWordStart) "ye" else "e"
                }
                'Ё' -> if (isAllCaps) "YO" else "Yo"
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
                'Ц' -> if (prev in CYR_VOWELS) (if (isAllCaps) "TS" else "Ts") else "S"
                'ц' -> if (prev in CYR_VOWELS) "ts" else "s"
                'Ч' -> if (isAllCaps) "CH" else "Ch"
                'ч' -> "ch"
                'Ш' -> if (isAllCaps) "SH" else "Sh"
                'ш' -> "sh"
                'Щ' -> if (isAllCaps) "SH" else "Sh"
                'щ' -> "sh"
                'Ъ', 'ъ' -> "ʼ"
                'Ы' -> "I"; 'ы' -> "i"
                'Ь', 'ь' -> ""
                'Э' -> "E"; 'э' -> "e"
                'Ю' -> if (isAllCaps) "YU" else "Yu"
                'ю' -> "yu"
                'Я' -> if (isAllCaps) "YA" else "Ya"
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
            .replace(O_UPPER_REGEX, "Ў")
            .replace(O_LOWER_REGEX, "ў")
            .replace(G_UPPER_REGEX, "Ғ")
            .replace(G_LOWER_REGEX, "ғ")
        val sb = StringBuilder(normalized.length)
        var i = 0
        while (i < normalized.length) {
            val ch = normalized[i]
            val prev = if (i > 0) normalized[i - 1] else ' '
            val next = if (i + 1 < normalized.length) normalized[i + 1] else '\u0000'
            val third = if (i + 2 < normalized.length) normalized[i + 2] else '\u0000'

            if ((ch == 's' || ch == 'S') && next in APOSTROPHES && (third == 'h' || third == 'H')) {
                sb.append(if (ch == 'S') 'С' else 'с')
                sb.append(if (third == 'H') 'Ҳ' else 'ҳ')
                i += 3
                continue
            }

            val pair = "$ch$next"
            val digraph = when (pair) {
                "SH", "Sh" -> "Ш"; "sh" -> "ш"
                "CH", "Ch" -> "Ч"; "ch" -> "ч"
                "YO", "Yo" -> "Ё"; "yo" -> "ё"
                "YU", "Yu" -> "Ю"; "yu" -> "ю"
                "YA", "Ya" -> "Я"; "ya" -> "я"
                "YE", "Ye" -> "Е"; "ye" -> "е"
                "TS", "Ts", "ts" -> {
                    val rest = normalized.substring(i + 2).lowercase()
                    val isLoanTs = rest.startsWith("iya") || rest.startsWith("iy") ||
                        rest.startsWith("ey") || rest.startsWith("ent") ||
                        rest.startsWith("ess") || rest.startsWith("ikl") ||
                        (rest.startsWith("er") && prev in LAT_VOWELS)
                    if (isLoanTs) (if (ch == 'T') "Ц" else "ц") else null
                }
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
                'E' -> if (!prev.isLetter() || prev in LAT_VOWELS) "Э" else "Е"
                'e' -> if (!prev.isLetter() || prev in LAT_VOWELS) "э" else "е"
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
                in APOSTROPHES -> "ъ"
                else -> ch.toString()
            }
            sb.append(mapped)
            i++
        }
        return sb.toString()
    }
}
