package com.starkIndustries.serviceJourney.workflow.engine;

import java.lang.reflect.Method;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.starkIndustries.serviceJourney.workflow.StateDefinition;
import com.starkIndustries.serviceJourney.workflow.WorkflowDefinition;
import com.starkIndustries.serviceJourney.workflow.YamlLoaderService;
import com.starkIndustries.serviceJourney.workflow.context.WorkflowContext;
import com.starkIndustries.serviceJourney.workflow.executor.WorkflowStepExecutor;

import lombok.extern.slf4j.Slf4j;


@Service
@Slf4j
public class WorkflowEngineService {

    @Autowired
    public YamlLoaderService yamlLoaderService;

    @Autowired
    public WorkflowStepExecutor workflowStepExecutor;


    public void execute(String workflow,
                        String state,
                        String eventType,
                        WorkflowContext workflowContext) {

        log.info("[Engine] Executing workflow='{}', state='{}', eventType='{}'",
                workflow, state, eventType);



        WorkflowDefinition workflowDefinition =
                yamlLoaderService
                        .getWorkflowConfig()
                        .getWorkflows()
                        .get(workflow);

        if (workflowDefinition == null) {
            log.error("[Engine] Workflow '{}' not found in YAML configuration", workflow);
            throw new RuntimeException("Workflow not found: " + workflow);
        }



        StateDefinition stateDefinition =
                workflowDefinition
                        .getStates()
                        .get(state);

        if (stateDefinition == null) {
            log.error("[Engine] State '{}' not found in workflow '{}'", state, workflow);
            throw new RuntimeException("State not found: " + state + " in workflow: " + workflow);
        }



        List<String> steps;

        try {

            String getterMethodName =
                    "getOn" +
                    Character.toUpperCase(eventType.charAt(0)) +
                    eventType.substring(1);

            Method getterMethod =
                    stateDefinition
                            .getClass()
                            .getMethod(getterMethodName);

            steps = (List<String>) getterMethod.invoke(stateDefinition);

        } catch (Exception e) {

            log.error("[Engine] Failed to resolve event type '{}' on state '{}'",
                    eventType, state, e);
            throw new RuntimeException(
                    "Failed to resolve event type: " + eventType, e);
        }

        if (steps == null || steps.isEmpty()) {
            log.warn("[Engine] No steps defined for eventType='{}' in state='{}'",
                    eventType, state);
            return;
        }

        log.info("[Engine] Resolved {} step(s) from YAML: {}", steps.size(), steps);
        log.info("[Engine] Context data: {}", workflowContext.getAll());



        for (String methodName : steps) {

            log.info("[Engine] Executing step: '{}'", methodName);

            try {

                Method method =
                        workflowStepExecutor
                                .getClass()
                                .getMethod(
                                        methodName,
                                        WorkflowContext.class);

                method.invoke(
                        workflowStepExecutor,
                        workflowContext);

                log.info("[Engine] Step '{}' completed successfully", methodName);

            } catch (NoSuchMethodException e) {

                log.error("[Engine] Method '{}' not found on WorkflowStepExecutor. "
                        + "Check workflow.yml matches executor methods.", methodName, e);
                throw new RuntimeException(
                        "Executor method not found: " + methodName, e);

            } catch (Exception e) {

                log.error("[Engine] Step '{}' failed during execution", methodName, e);
                throw new RuntimeException(
                        "Failed to execute step: " + methodName, e);
            }
        }

        log.info("[Engine] Workflow execution complete — workflow='{}', state='{}', eventType='{}'",
                workflow, state, eventType);
    }
}