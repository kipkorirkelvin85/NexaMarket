package com.example.backend.analytics;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Repository
public class AnalyticsRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public AnalyticsRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> one(String sql, MapSqlParameterSource parameters) {
        List<Map<String, Object>> rows = jdbc.queryForList(sql, parameters);
        return rows.isEmpty() ? Map.of() : rows.getFirst();
    }

    public List<Map<String, Object>> rows(String sql, MapSqlParameterSource parameters) {
        return jdbc.queryForList(sql, parameters);
    }

    public BigDecimal decimal(String sql, MapSqlParameterSource parameters) {
        BigDecimal value = jdbc.queryForObject(sql, parameters, BigDecimal.class);
        return value == null ? BigDecimal.ZERO : value;
    }

    public long count(String sql, MapSqlParameterSource parameters) {
        Long value = jdbc.queryForObject(sql, parameters, Long.class);
        return value == null ? 0 : value;
    }
}
