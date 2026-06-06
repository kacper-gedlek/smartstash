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
public class Stash {
    private Long id;
    private String serialNumber;
    private String name;
    private LocalDateTime registeredAt;
}
