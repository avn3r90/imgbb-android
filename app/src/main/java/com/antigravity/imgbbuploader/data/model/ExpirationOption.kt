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

enum class VideoExpirationOption(val label: String, val param: String, val seconds: Long) {
    ONE_HOUR("1 godzina", "1h", 3600),
    TWELVE_HOURS("12 godzin", "12h", 43200),
    TWENTY_FOUR_HOURS("24 godziny (1 dzień)", "24h", 86400),
    SEVENTY_TWO_HOURS("72 godziny (3 dni)", "72h", 259200);

    companion object {
        fun fromSeconds(seconds: Long): VideoExpirationOption {
            return entries.firstOrNull { it.seconds == seconds } ?: TWENTY_FOUR_HOURS
        }
        fun toParam(seconds: Long): String {
            return fromSeconds(seconds).param
        }
    }
}
