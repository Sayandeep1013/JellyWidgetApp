package studio.jellico.pocket;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** All actions are serialized on the main thread. Time is injected in tests. */
final class State {
    static final int FOCUS_SECONDS = 25 * 60;
    static final int TARGET = 8;
    int glasses;
    int seconds = FOCUS_SECONDS;
    long end;
    long dateUntil;
    boolean clear;
    boolean military = true;
    String day = "";

    void advance(long now, String today) {
        if (!today.equals(day)) {
            day = today;
            glasses = 0;
        }
        if (dateUntil - now > 3500 || now >= dateUntil) dateUntil = 0;
        if (end > now + FOCUS_SECONDS*1000L) end = now + FOCUS_SECONDS*1000L;
        if (end > 0) {
            seconds = (int)Math.max(0, (end - now + 999) / 1000);
            if (seconds == 0) end = 0;
        }
    }

    void handle(String action, long now, String today) {
        advance(now, today);
        switch (action) {
            case "add": glasses = Math.min(TARGET, glasses+1); break;
            case "undo": glasses = Math.max(0, glasses-1); break;
            case "reset": end = 0; seconds = FOCUS_SECONDS; break;
            case "toggle":
                if (seconds == 0) seconds = FOCUS_SECONDS;
                end = end > 0 ? 0 : now + seconds*1000L;
                break;
            case "format": military = !military; dateUntil = 0; break;
            case "date": dateUntil = now + 3500; break;
            case "clear": clear = !clear; break;
        }
    }

    String digits(long now) {
        String pattern = now < dateUntil ? "MMdd" : military ? "HHmm" : "hhmm";
        return Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern(pattern, Locale.US));
    }

    String remaining() {
        return String.format(Locale.US,"%02d:%02d",seconds/60,seconds%60);
    }
}
