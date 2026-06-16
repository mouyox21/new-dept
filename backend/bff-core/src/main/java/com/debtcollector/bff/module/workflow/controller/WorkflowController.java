package com.debtcollector.bff.module.workflow.controller;

import com.debtcollector.bff.module.workflow.dto.WorkflowTaskDto;
import com.debtcollector.bff.module.workflow.service.IWorkflowService;
import com.debtcollector.bff.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workflow")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Workflow BPMN", description = "Endpoints d'orchestration des processus de recouvrement (Flowable)")
public class WorkflowController {

    private final IWorkflowService workflowService;

    @PostMapping("/start")
    @Operation(summary = "Démarrer le processus de recouvrement Flowable pour un dossier")
    public ApiResponse<String> startProcess(@RequestParam Long dossierId) {
        log.info("Requête de démarrage de processus pour le dossier {}", dossierId);
        String instanceId = workflowService.startRecouvrementProcess(dossierId);
        return ApiResponse.success(instanceId, "Processus initié avec succès");
    }

    @GetMapping("/tasks")
    @Operation(summary = "Récupérer la liste des tâches actives pour un groupe ou agent")
    public ApiResponse<List<WorkflowTaskDto>> getActiveTasks(@RequestParam String assignee) {
        log.info("Récupération des tâches actives pour {}", assignee);
        List<WorkflowTaskDto> tasks = workflowService.getActiveTasks(assignee);
        return ApiResponse.success(tasks, "Tâches récupérées avec succès");
    }

    @PostMapping("/tasks/{taskId}/complete")
    @Operation(summary = "Compléter une tâche utilisateur et orienter la suite du workflow")
    public ApiResponse<Void> completeTask(
            @PathVariable String taskId,
            @RequestParam String status,
            @RequestParam(required = false, defaultValue = "") String comment) {
        log.info("Validation/clôture de la tâche ID {} (Statut final: {})", taskId, status);
        workflowService.completeTask(taskId, status, comment);
        return ApiResponse.success(null, "Tâche validée avec succès");
    }
}
