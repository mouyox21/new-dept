package com.debtcollector.bff.module.workflow.service;

import com.debtcollector.bff.module.workflow.dto.WorkflowTaskDto;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class WorkflowServiceTest {

    @Mock private RuntimeService runtimeService;
    @Mock private TaskService taskService;
    @Mock private ProcessInstance processInstance;
    @Mock private Task task;
    @Mock private TaskQuery taskQuery;

    private WorkflowServiceImpl workflowService;

    @BeforeEach
    void setUp() {
        workflowService = new WorkflowServiceImpl(runtimeService, taskService);
    }

    @Test
    void testStartRecouvrementProcessSuccess() {
        when(runtimeService.startProcessInstanceByKey(eq("recouvrementProcess"), anyMap()))
                .thenReturn(processInstance);
        when(processInstance.getId()).thenReturn("proc-123");

        String processId = workflowService.startRecouvrementProcess(1L);

        assertEquals("proc-123", processId);
        verify(runtimeService, times(1)).startProcessInstanceByKey(eq("recouvrementProcess"), anyMap());
    }

    @Test
    void testCompleteTaskSuccess() {
        doNothing().when(taskService).complete(eq("task-456"), anyMap());

        workflowService.completeTask("task-456", "VALIDE", "Tâche validée avec succès");

        verify(taskService, times(1)).complete(eq("task-456"), anyMap());
    }

    @Test
    void testGetActiveTasks() {
        when(taskService.createTaskQuery()).thenReturn(taskQuery);
        when(taskQuery.taskCandidateOrAssigned("agent1")).thenReturn(taskQuery);
        when(taskQuery.orderByTaskCreateTime()).thenReturn(taskQuery);
        when(taskQuery.desc()).thenReturn(taskQuery);
        when(taskQuery.list()).thenReturn(List.of(task));

        when(task.getId()).thenReturn("task-456");
        when(task.getName()).thenReturn("Contacter Client");
        when(task.getProcessInstanceId()).thenReturn("proc-123");
        when(task.getCreateTime()).thenReturn(new Date());
        when(task.getAssignee()).thenReturn("agent1");

        Map<String, Object> vars = new HashMap<>();
        vars.put("dossierId", 1L);
        when(taskService.getVariables("task-456")).thenReturn(vars);

        List<WorkflowTaskDto> tasks = workflowService.getActiveTasks("agent1");

        assertNotNull(tasks);
        assertEquals(1, tasks.size());
        assertEquals("task-456", tasks.get(0).getId());
        assertEquals("Contacter Client", tasks.get(0).getName());
        verify(taskService, times(1)).createTaskQuery();
    }
}
