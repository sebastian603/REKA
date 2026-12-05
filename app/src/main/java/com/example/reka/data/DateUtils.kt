package com.example.reka.ui

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Turns the text from Supabase into a Date.
 * Example input: "2026-12-01T11:30:15.123456+00:00"
 * Returns null if the text is empty or can't be read.
 */
fun parseDate(value: String?): Date? {
    if (value.isNullOrBlank()) return null

    // Tidy the text: use "T" between date and time, and drop the fraction of a second
    var text = value.trim()
        .replace(' ', 'T')
        .replace(Regex("\\.\\d+"), "")

    val pattern = if (text.length == 10) {
        "yyyy-MM-dd"  // date only
    } else {
        // No time zone in the text? Treat it as UTC ("Z").
        if (!text.contains(Regex("(Z|[+-]\\d{2}:\\d{2})$"))) text += "Z"
        "yyyy-MM-dd'T'HH:mm:ssXXX"
    }

    return try {
        SimpleDateFormat(pattern, Locale.US).parse(text)
    } catch (e: ParseException) {
        null
    }
}

/** Example output: "Tuesday, 1 December 2026" (in the phone's time zone) */
fun formatDate(date: Date?): String {
    if (date == null) return "No date"
    return SimpleDateFormat("EEEE, d MMMM yyyy", Locale.ENGLISH).format(date)
}

/** Decides which header a journal belongs under */
fun sectionLabel(date: Date?): String {
    if (date == null) return "Earlier"

    val today = Date()
    val yesterday = Calendar.getInstance()
        .apply { add(Calendar.DAY_OF_YEAR, -1) }  // now minus one day
        .time

    // Two dates are the same day if they format to the same text
    return when (formatDate(date)) {
        formatDate(today) -> "Today"
        formatDate(yesterday) -> "Yesterday"
        else -> "Earlier"
    }
}

/** The phone's current date and time as text, e.g. "2026-12-01T18:49:00+07:00" */
fun currentTimestamp(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(Date())