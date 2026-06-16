package com.debtcollector.bff.module.workflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowTaskDto {
    private String id;
    private String name;
    private String processInstanceId;
    private Date createTime;
    private String assignee;
    private Map<String, Object> variables;
}
