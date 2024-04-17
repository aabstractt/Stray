package it.bitrule.stray.common.utils.date;

import lombok.NonNull;
import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.Nullable;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.concurrent.TimeUnit;

@UtilityClass
public final class DateUtils {

    private final static @NonNull SimpleDateFormat FORMAT = new SimpleDateFormat("dd-MM-yy HH:mm:ss");

    public @NonNull Long parseFromInput(@Nullable String input) {
        if (input == null || input.isEmpty()) {
            return -1L;
        }

        long result = 0L;
        StringBuilder number = new StringBuilder();

        for (int i = 0; i < input.length(); ++i) {
            char c = input.charAt(i);
            if (Character.isDigit(c)) {
                number.append(c);

                continue;
            }

            if (!Character.isLetter(c)) {
                continue;
            }

            String numberString = number.toString();
            if (numberString.isEmpty()) {
                continue;
            }

            result += convertInputToLong(Integer.parseInt(numberString), c);
            number = new StringBuilder();
        }

        return result == 0L ? -1L : result;
    }

    private long convertInputToLong(int value, char unit) {
        return switch (unit) {
            case 'M' -> (long) value * TimeUnit.DAYS.toMillis(30L);
            case 'd' -> (long) value * TimeUnit.DAYS.toMillis(1L);
            case 'h' -> (long) value * TimeUnit.HOURS.toMillis(1L);
            case 'm' -> (long) value * TimeUnit.MINUTES.toMillis(1L);
            case 's' -> (long) value * TimeUnit.SECONDS.toMillis(1L);
            case 'y' -> (long) value * TimeUnit.DAYS.toMillis(365L);
            default -> -1L;
        };
    }

    public @NonNull Long parseDate(@Nullable String format) {
        if (format == null || format.isEmpty()) {
            return -1L;
        }

        try {
            return FORMAT.parse(format).getTime();
        } catch (Exception e) {
            e.printStackTrace(System.out);
        }

        return 1000L;
    }

    public String parseMillis(long millis) {
        String value = "";
        int days = (int)(millis / 86400000L);
        if (days > 0) {
            millis -= (long)days * 86400000L;
            value = value + days + "d ";
        }

        int hours = (int)(millis / 3600000L);
        if (hours > 0) {
            millis -= (long)hours * 3600000L;
            value = value + hours + "h ";
        }

        int minutes = (int)(millis / 60000L);
        if (minutes > 0) {
            millis -= (long)minutes * 60000L;
            value = value + minutes + "m ";
        }

        int seconds = (int)(millis / 1000L);
        if (seconds > 0) {
            value = value + seconds + "s";
        }

        return value.trim();
    }

    public static @NonNull String niceTime(final int seconds) {
        return niceTimeLong(seconds * 1000);
    }

    public static @NonNull String niceTimeLong(long millis) {
        final int sec = (int) (millis / 1000 % 60);
        final int min = (int) (millis / 60000 % 60);
        final int h = (int) (millis / 3600000 % 24);

        StringBuilder stringBuilder = new StringBuilder();
        if (h > 0) {
            stringBuilder.append(h < 10 ? "0" : "").append(h).append(":");
        }

        return stringBuilder.append(min < 10 ? "0" : "").append(min).append(":").append(sec < 10 ? "0" : "").append(sec).toString();
    }

    public @NonNull String niceTimeMillis(long value) {
        return new DecimalFormat("0.0").format(value * 0.001D) + 's';
    }

    public static @NonNull String parseLong(@NonNull Long time) {
        return FORMAT.format(time);
    }

    public static @NonNull String now() {
        return parseLong(System.currentTimeMillis());
    }
}