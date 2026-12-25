package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** One last displayed value per clock. Both clocks are used on the render thread only. */
final class HudClock {
    private final boolean local;
    private DateTimeFormatter formatter;
    private String datePattern, text;
    private boolean hour24, seconds;
    private long lastUnit;

    HudClock(boolean local) { this.local = local; }

    // Local input is epoch seconds; game input is seconds since in-game midnight.
    String format(long second, boolean hour24, boolean seconds, String datePattern) {
        Locale locale = Locale.getDefault(Locale.Category.FORMAT);
        long unit = seconds ? second : Math.floorDiv(second, 60L);
        if (formatter == null || this.hour24 != hour24 || this.seconds != seconds
                || !datePattern.equals(this.datePattern) || !locale.equals(formatter.getLocale())) {
            this.hour24 = hour24;
            this.seconds = seconds;
            this.datePattern = datePattern;
            String pattern = datePattern.isEmpty() ? "" : datePattern + "  ";
            pattern += (hour24 ? "HH:mm" : "h:mm") + (seconds ? ":ss" : "") + (hour24 ? "" : " a");
            formatter = DateTimeFormatter.ofPattern(pattern, locale);
        } else if (unit == lastUnit) return text;
        text = local ? formatter.format(Instant.ofEpochSecond(second).atZone(ZoneId.systemDefault()))
                : formatter.format(LocalTime.ofSecondOfDay(second));
        lastUnit = unit;
        return text;
    }
}
