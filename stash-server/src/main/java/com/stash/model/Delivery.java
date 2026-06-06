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
public class Delivery {
    private Long id;
    private Long stashId;
    private String description;
    private String accessCode;
    private DeliveryStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime deliveredAt;
}
