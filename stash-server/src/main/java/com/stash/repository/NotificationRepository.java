package com.stash.repository;

import com.stash.model.Notification;
import org.springframework.beans.factory.annotation.Autowired;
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

@Repository
public class NotificationRepository {
    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    private final RowMapper<Notification> notificationRowMapper = new RowMapper<Notification>() {
        @Override
        public Notification mapRow(ResultSet rs, int rowNum) throws SQLException {
            return Notification.builder()
                    .id(rs.getLong("id"))
                    .stashId(rs.getLong("stash_id"))
                    .deliveryId(rs.getLong("delivery_id"))
                    .message(rs.getString("message"))
                    .createdAt(rs.getTimestamp("created_at").toLocalDateTime())
                    .isRead(rs.getBoolean("is_read"))
                    .build();
        }
    };

    public Notification save(Notification notification) {
        String sql = "INSERT INTO notifications (stash_id, delivery_id, message, created_at, is_read) " +
                "VALUES (:stashId, :deliveryId, :message, :createdAt, :isRead)";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("stashId", notification.getStashId())
                .addValue("deliveryId", notification.getDeliveryId())
                .addValue("message", notification.getMessage())
                .addValue("createdAt", Timestamp.valueOf(notification.getCreatedAt()))
                .addValue("isRead", notification.isRead());
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(sql, params, keyHolder, new String[]{"id"});
        if (keyHolder.getKey() != null) {
            notification.setId(keyHolder.getKey().longValue());
        }
        return notification;
    }

    public List<Notification> findAllByStashId(Long stashId) {
        String sql = "SELECT * FROM notifications WHERE stash_id = :stashId ORDER BY created_at DESC";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("stashId", stashId);
        return jdbcTemplate.query(sql, params, notificationRowMapper);
    }
}
