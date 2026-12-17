package com.nksell;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import java.text.DecimalFormat;
import java.util.Locale;

public final class Text {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final String PREFIX = "<dark_gray>[<gold>NKsell<dark_gray>] <gray>";
    private static String symbol = "$";

    private Text() {
    }

    public static void setSymbol(String s) {
        symbol = s == null ? "$" : s;
    }

    /** MiniMessage component na walang italic (para sa item names/lore). */
    public static Component c(String s) {
        return MM.deserialize("<!italic>" + s);
    }

    public static void send(CommandSender to, String msg) {
        to.sendMessage(MM.deserialize(PREFIX + msg));
    }

    public static String money(double v) {
        double a = Math.abs(v);
        String s;
        if (a >= 1e12) {
            s = trim(v / 1e12) + "T";
        } else if (a >= 1e9) {
            s = trim(v / 1e9) + "B";
        } else if (a >= 1e6) {
            s = trim(v / 1e6) + "M";
        } else {
            s = new DecimalFormat("#,##0.##").format(v);
        }
        return symbol + s;
    }

    private static String trim(double v) {
        return new DecimalFormat("#,##0.##").format(v);
    }

    public static String mult(double m) {
        return new DecimalFormat("0.0#").format(m) + "x";
    }

    public static String pretty(Material m) {
        String[] parts = m.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.toString();
    }

    /** Tumatanggap ng 1500, 1.5k, 2m, 3b, 1,000 */
    public static double parseAmount(String raw) {
        String s = raw.trim().toLowerCase(Locale.ROOT).replace(",", "").replace("_", "");
        double mul = 1;
        if (s.endsWith("k")) {
            mul = 1e3;
            s = s.substring(0, s.length() - 1);
        } else if (s.endsWith("m")) {
            mul = 1e6;
            s = s.substring(0, s.length() - 1);
        } else if (s.endsWith("b")) {
            mul = 1e9;
            s = s.substring(0, s.length() - 1);
        } else if (s.endsWith("t")) {
            mul = 1e12;
            s = s.substring(0, s.length() - 1);
        }
        double v = Double.parseDouble(s) * mul;
        if (Double.isNaN(v) || Double.isInfinite(v)) throw new NumberFormatException("invalid");
        return v;
    }

    public static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
