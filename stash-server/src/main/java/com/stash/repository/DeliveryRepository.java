package com.stash.repository;

import com.stash.model.Delivery;
import com.stash.model.DeliveryStatus;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class DeliveryRepository {
    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    private final RowMapper<Delivery> deliveryRowMapper = new RowMapper<Delivery>() {
        @Override
        public Delivery mapRow(ResultSet rs, int rowNum) throws SQLException {
            Timestamp deliveredAtTs = rs.getTimestamp("delivered_at");
            LocalDateTime deliveredAt = deliveredAtTs != null ? deliveredAtTs.toLocalDateTime() : null;

            return Delivery.builder()
                    .id(rs.getLong("id"))
                    .stashId(rs.getLong("stash_id"))
                    .description(rs.getString("description"))
                    .accessCode(rs.getString("access_code"))
                    .status(DeliveryStatus.valueOf(rs.getString("status")))
                    .createdAt(rs.getTimestamp("created_at").toLocalDateTime())
                    .deliveredAt(deliveredAt)
                    .build();
        }
    };

    public Delivery save(Delivery delivery) {
        String sql = "INSERT INTO deliveries (stash_id, description, access_code, status, created_at, delivered_at) " +
                "VALUES (:stashId, :description, :accessCode, :status, :createdAt, :deliveredAt)";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("stashId", delivery.getStashId())
                .addValue("description", delivery.getDescription())
                .addValue("accessCode", delivery.getAccessCode())
                .addValue("status", delivery.getStatus().name())
                .addValue("createdAt", Timestamp.valueOf(delivery.getCreatedAt()))
                .addValue("deliveredAt", delivery.getDeliveredAt() != null ? Timestamp.valueOf(delivery.getDeliveredAt()) : null);
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(sql, params, keyHolder, new String[]{"id"});
        if (keyHolder.getKey() != null) {
            delivery.setId(keyHolder.getKey().longValue());
        }
        return delivery;
    }

    public Optional<Delivery> findByStashIdAndAccessCodeAndStatus(Long stashId, String accessCode, DeliveryStatus status) {
        String sql = "SELECT * FROM deliveries WHERE stash_id = :stashId AND access_code = :accessCode AND status = :status";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("stashId", stashId)
                .addValue("accessCode", accessCode)
                .addValue("status", status.name());
        try {
            Delivery delivery = jdbcTemplate.queryForObject(sql, params, deliveryRowMapper);
            return Optional.ofNullable(delivery);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<Delivery> findAllByStashId(Long stashId) {
        String sql = "SELECT * FROM deliveries WHERE stash_id = :stashId ORDER BY created_at DESC";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("stashId", stashId);
        return jdbcTemplate.query(sql, params, deliveryRowMapper);
    }

    public Optional<Delivery> findById(Long id) {
        String sql = "SELECT * FROM deliveries WHERE id = :id";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id);
        try {
            Delivery delivery = jdbcTemplate.queryForObject(sql, params, deliveryRowMapper);
            return Optional.ofNullable(delivery);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public boolean deleteById(Long id) {
        String sql = "DELETE FROM deliveries WHERE id = :id";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id);
        int affected = jdbcTemplate.update(sql, params);
        return affected > 0;
    }

    public void updateStatus(Long id, DeliveryStatus status, LocalDateTime deliveredAt) {
        String sql = "UPDATE deliveries SET status = :status, delivered_at = :deliveredAt WHERE id = :id";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("status", status.name())
                .addValue("deliveredAt", deliveredAt != null ? Timestamp.valueOf(deliveredAt) : null);
        jdbcTemplate.update(sql, params);
    }
}
