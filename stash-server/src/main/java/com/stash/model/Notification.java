package com.stash.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {
    private Long id;
    private Long stashId;
    private Long deliveryId;
    private String message;
    private LocalDateTime createdAt;
    private boolean isRead;
}
