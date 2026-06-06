package com.stash.repository;

import com.stash.model.Stash;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class StashRepository {
    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    private final RowMapper<Stash> stashRowMapper = new RowMapper<Stash>() {
        @Override
        public Stash mapRow(ResultSet rs, int rowNum) throws SQLException {
            return Stash.builder()
                    .id(rs.getLong("id"))
                    .serialNumber(rs.getString("serial_number"))
                    .name(rs.getString("name"))
                    .registeredAt(rs.getTimestamp("registered_at").toLocalDateTime())
                    .build();
        }
    };

    public Stash save(Stash stash) {
        String sql = "INSERT INTO stashes (serial_number, name, registered_at) VALUES (:serialNumber, :name, :registeredAt)";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("serialNumber", stash.getSerialNumber())
                .addValue("name", stash.getName())
                .addValue("registeredAt", Timestamp.valueOf(stash.getRegisteredAt()));
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(sql, params, keyHolder, new String[]{"id"});
        if (keyHolder.getKey() != null) {
            stash.setId(keyHolder.getKey().longValue());
        }
        return stash;
    }

    public Optional<Stash> findBySerialNumber(String serialNumber) {
        String sql = "SELECT * FROM stashes WHERE serial_number = :serialNumber";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("serialNumber", serialNumber);
        try {
            Stash stash = jdbcTemplate.queryForObject(sql, params, stashRowMapper);
            return Optional.ofNullable(stash);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public Optional<Stash> findById(Long id) {
        String sql = "SELECT * FROM stashes WHERE id = :id";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id);
        try {
            Stash stash = jdbcTemplate.queryForObject(sql, params, stashRowMapper);
            return Optional.ofNullable(stash);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<Stash> findAll() {
        String sql = "SELECT * FROM stashes";
        return jdbcTemplate.query(sql, stashRowMapper);
    }
}
