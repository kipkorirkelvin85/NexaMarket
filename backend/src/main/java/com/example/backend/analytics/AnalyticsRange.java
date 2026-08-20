package com.example.backend.analytics;

import com.example.backend.analytics.dto.AnalyticsDtos.Period;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

record AnalyticsRange(LocalDate from, LocalDate to, LocalDate previousFrom,
                      LocalDate previousTo, String granularity) {
    static AnalyticsRange resolve(LocalDate requestedFrom, LocalDate requestedTo) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate to = requestedTo == null ? today : requestedTo;
        LocalDate from = requestedFrom == null ? to.minusDays(29) : requestedFrom;
        if (from.isAfter(to)) throw new IllegalArgumentException("Analytics 'from' date must not be after 'to'.");
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days > 1_827) throw new IllegalArgumentException("Analytics range cannot exceed five years.");
        LocalDate previousTo = from.minusDays(1);
        LocalDate previousFrom = previousTo.minusDays(days - 1);
        String granularity = days <= 45 ? "DAY" : days <= 180 ? "WEEK" : "MONTH";
        return new AnalyticsRange(from, to, previousFrom, previousTo, granularity);
    }

    Period dto() { return new Period(from, to, previousFrom, previousTo, granularity); }

    MapSqlParameterSource current() {
        return new MapSqlParameterSource()
                .addValue("from", start(from)).addValue("to", end(to));
    }

    MapSqlParameterSource previous() {
        return new MapSqlParameterSource()
                .addValue("from", start(previousFrom)).addValue("to", end(previousTo));
    }

    MapSqlParameterSource currentWith(String key, Object value) {
        return current().addValue(key, value);
    }

    String bucket(String timestampExpression) {
        return switch (granularity) {
            case "WEEK" -> "DATE_SUB(DATE(" + timestampExpression + "), INTERVAL WEEKDAY(" + timestampExpression + ") DAY)";
            case "MONTH" -> "STR_TO_DATE(DATE_FORMAT(" + timestampExpression + ", '%Y-%m-01'), '%Y-%m-%d')";
            default -> "DATE(" + timestampExpression + ")";
        };
    }

    private static LocalDateTime start(LocalDate date) { return date.atStartOfDay(); }
    private static LocalDateTime end(LocalDate inclusiveDate) { return inclusiveDate.plusDays(1).atStartOfDay(); }
}
