package hu.mostoha.mobile.kmp.huki.util.formatter

import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

actual class LocalizedDateFormatter {
    actual fun formatMonthYear(date: LocalDate): String {
        val month = date.toJavaLocalDate()
            .format(DateTimeFormatter.ofPattern("MMMM", Locale.getDefault()))
            .replaceFirstChar { it.uppercase() }
        return "${date.year} $month"
    }

    actual fun formatNumericDate(date: LocalDate): String {
        val locale = Locale.getDefault()
        val pattern = DateTimeFormatterBuilder
            .getLocalizedDateTimePattern(FormatStyle.SHORT, null, IsoChronology.INSTANCE, locale)
            .replace(TWO_DIGIT_YEAR, "y")
        return date.toJavaLocalDate().format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    private companion object {
        /**
         * The short style's two-digit year, e.g. "M/d/yy".
         */
        val TWO_DIGIT_YEAR = Regex("(?<!y)yy(?!y)")
    }
}
