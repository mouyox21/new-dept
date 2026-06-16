package com.debtcollector.bff.module.workflow.service;

import com.debtcollector.bff.module.workflow.dto.WorkflowTaskDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class WorkflowServiceImpl implements IWorkflowService {

    private final RuntimeService runtimeService;
    private final TaskService taskService;

    @Override
    public String startRecouvrementProcess(Long dossierId) {
        log.info("BPMN: Démarrage du processus de recouvrement pour le dossier ID {}", dossierId);

        Map<String, Object> variables = new HashMap<>();
        variables.put("dossierId", dossierId);

        ProcessInstance processInstance = runtimeService.startProcessInstanceByKey("recouvrementProcess", variables);
        log.info("BPMN: Processus démarré avec succès. Instance ID: {}", processInstance.getId());
        return processInstance.getId();
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkflowTaskDto> getActiveTasks(String groupOrUser) {
        log.info("BPMN: Récupération des tâches actives pour: {}", groupOrUser);

        List<Task> tasks = taskService.createTaskQuery()
                .taskCandidateOrAssigned(groupOrUser)
                .orderByTaskCreateTime().desc()
                .list();

        return tasks.stream().map(task -> {
            Map<String, Object> vars = taskService.getVariables(task.getId());
            return WorkflowTaskDto.builder()
                    .id(task.getId())
                    .name(task.getName())
                    .processInstanceId(task.getProcessInstanceId())
                    .createTime(task.getCreateTime())
                    .assignee(task.getAssignee())
                    .variables(vars)
                    .build();
        }).toList();
    }

    @Override
    public void completeTask(String taskId, String status, String comment) {
        log.info("BPMN: Clôture de la tâche ID {} avec statut {} (Commentaire: {})", taskId, status, comment);

        Map<String, Object> variables = new HashMap<>();
        variables.put("status", status);
        variables.put("comment", comment);

        taskService.complete(taskId, variables);
        log.info("BPMN: Tâche ID {} clôturée.", taskId);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getTaskVariables(String taskId) {
        return taskService.getVariables(taskId);
    }
}
