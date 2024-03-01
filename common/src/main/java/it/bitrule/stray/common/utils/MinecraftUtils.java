package it.bitrule.stray.common.utils;

import lombok.NonNull;

import java.util.regex.Pattern;


public final class MinecraftUtils {

    public static final Pattern STRIP_COLOR_PATTERN = Pattern.compile("(?i)" + String.valueOf('§') + "[0-9A-FK-ORXSGJM]");

    public final static @NonNull String ERROR_PREFIX = "§4§lError §8» §c";

    public static String translateAlternateColorCodes(@NonNull String textToTranslate) {
        char ESCAPE = '\u00A7';
        char altFormatChar = '&';

        char[] b = textToTranslate.toCharArray();
        for (int i = 0; i < b.length - 1; i++) {
            if (b[i] != altFormatChar || "0123456789AaBbCcDdEeFfGgHhIiJjMmNnPpQqSsTtUuKkLlOoRrSs".indexOf(b[i + 1]) == -1) {
                continue;
            }

            b[i] = ESCAPE;
            b[i + 1] = Character.toLowerCase(b[i + 1]);
        }

        return new String(b);
    }

    public static String stripColor(String input) {
        return input == null ? null : STRIP_COLOR_PATTERN.matcher(input).replaceAll("");
    }

    public static @NonNull String restripText(@NonNull String input) {
        return stripColor(translateAlternateColorCodes(input));
    }
}