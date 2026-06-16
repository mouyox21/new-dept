package com.debtcollector.bff.module.analytics.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalKpisDto implements Serializable {
    private static final long serialVersionUID = 1L;
    private Double totalOutstanding;
    private Double totalInitial;
    private Double recoveredAmount;
    private Double recoveryRate;
    private Long activeDossiersCount;
    private Long resolvedDossiersCount;
}
