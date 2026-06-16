package com.debtcollector.bff.module.reclamation.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDto {
    private Long id;
    private String username;
    private String message;
    private Boolean lu;
    private LocalDateTime envoyeLe;
}
