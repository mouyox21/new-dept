package com.debtcollector.bff.module.workflow.service;

import com.debtcollector.bff.module.workflow.dto.WorkflowTaskDto;

import java.util.List;
import java.util.Map;

public interface IWorkflowService {
    String startRecouvrementProcess(Long dossierId);
    List<WorkflowTaskDto> getActiveTasks(String groupOrUser);
    void completeTask(String taskId, String status, String comment);
    Map<String, Object> getTaskVariables(String taskId);
}
