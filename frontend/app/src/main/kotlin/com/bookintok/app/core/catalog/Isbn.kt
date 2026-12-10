package com.bookintok.app.core.catalog

/** ISBN validation, the same as the server's, so typos are caught before any request. */
object Isbn {

    /**
     * Returns the ISBN-13 of an ISBN-10 or ISBN-13 (hyphens and spaces are ignored),
     * or null when it is not a valid ISBN. Barcodes of other products are not ISBNs.
     */
    fun normalize(raw: String): String? {
        val value = raw.filterNot { it == '-' || it.isWhitespace() }.uppercase()
        return when {
            value.length == 13 && value.all(Char::isDigit) && (value.startsWith("978") || value.startsWith("979")) ->
                value.takeIf { checkDigit13(it.take(12)) == it[12] }

            value.length == 10 && value.take(9).all(Char::isDigit) && checkDigit10(value.take(9)) == value[9] ->
                "978${value.take(9)}".let { it + checkDigit13(it) }

            else -> null
        }
    }

    private fun checkDigit13(first12: String): Char {
        val sum = first12.mapIndexed { i, c -> (c - '0') * if (i % 2 == 0) 1 else 3 }.sum()
        return '0' + (10 - sum % 10) % 10
    }

    private fun checkDigit10(first9: String): Char {
        val sum = first9.mapIndexed { i, c -> (c - '0') * (10 - i) }.sum()
        val digit = (11 - sum % 11) % 11
        return if (digit == 10) 'X' else '0' + digit
    }
}
