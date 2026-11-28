package com.globalcorp.heritage.web;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Component;

/** Formatting helpers for templates, used as {@code ${@fmt.money(x)}}. */
@Component("fmt")
public class Fmt {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);

    public String money(BigDecimal amount) {
        if (amount == null) {
            return "";
        }
        return NumberFormat.getCurrencyInstance(Locale.US).format(amount);
    }

    /** Whole dollars for large, round figures such as coverage limits: "$250,000". */
    public String wholeMoney(BigDecimal amount) {
        if (amount == null) {
            return "";
        }
        NumberFormat f = NumberFormat.getCurrencyInstance(Locale.US);
        f.setMaximumFractionDigits(0);
        f.setMinimumFractionDigits(0);
        return f.format(amount);
    }

    /** Signed amount for ledgers: "+$1,200.00" / "-$45.10". */
    public String signedMoney(BigDecimal amount) {
        if (amount == null) {
            return "";
        }
        String abs = money(amount.abs());
        return amount.signum() < 0 ? "-" + abs : "+" + abs;
    }

    public String date(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }

    /** Turns ENUM_NAMES into "Enum names". */
    public String label(Enum<?> value) {
        if (value == null) {
            return "";
        }
        String s = value.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
