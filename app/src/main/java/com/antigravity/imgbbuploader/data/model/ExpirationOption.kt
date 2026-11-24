package com.antigravity.imgbbuploader.data.model

enum class ExpirationOption(val label: String, val seconds: Long) {
    FIVE_MINUTES("5 minut", 300),
    FIFTEEN_MINUTES("15 minut", 900),
    ONE_HOUR("1 godzina", 3600),
    ONE_DAY("1 dzień", 86400),
    THREE_DAYS("3 dni", 259200),
    ONE_WEEK("1 tydzień", 604800),
    ONE_MONTH("1 miesiąc (30 dni)", 2592000),
    NEVER("Nigdy (bez limitu)", 0);

    companion object {
        fun fromSeconds(seconds: Long): ExpirationOption {
            return entries.firstOrNull { it.seconds == seconds } ?: NEVER
        }
    }
}
