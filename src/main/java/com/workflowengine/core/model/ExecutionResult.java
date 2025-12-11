package com.workflowengine.core.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Represents the final result of a workflow execution.
 * 
 * This class captures all the outcome information from a completed workflow execution,
 * including the final document state, execution trace, success status, and timing data.
 * It provides methods for serialization and accessing execution details.
 * 
 * @since 1.0.0
 */
public final class ExecutionResult {
    
    private final String workflowId;
    private final String executionId;
    private final String finalAction;
    private final JsonNode documentState;
    private final List<NodeExecution> trace;
    private final boolean success;
    private final Optional<String> errorMessage;
    private final Duration totalDuration;
    private final ObjectMapper objectMapper;
    
    /**
     * Constructs a new ExecutionResult with the specified parameters.
     * 
     * @param workflowId the workflow identifier (must not be null or empty)
     * @param executionId the execution identifier (must not be null or empty)
     * @param finalAction the final action taken (must not be null or empty)
     * @param documentState the final document state (must not be null)
     * @param trace the list of node executions (must not be null)
     * @param success whether the execution was successful
     * @param errorMessage optional error message (can be null)
     * @param totalDuration the total execution duration (must not be null)
     * @param objectMapper the ObjectMapper for JSON operations (must not be null)
     * @throws IllegalArgumentException if validation fails
     */
    public ExecutionResult(
            String workflowId,
            String executionId,
            String finalAction,
            JsonNode documentState,
            List<NodeExecution> trace,
            boolean success,
            Optional<String> errorMessage,
            Duration totalDuration) {
        
        this.workflowId = validateIdentifier(workflowId, "workflowId");
        this.executionId = validateIdentifier(executionId, "executionId");
        this.finalAction = validateAction(finalAction);
        this.documentState = Objects.requireNonNull(documentState, "documentState must not be null");
        this.trace = Collections.unmodifiableList(new ArrayList<>(
                Objects.requireNonNull(trace, "trace must not be null")));
        this.success = success;
        this.errorMessage = Objects.requireNonNull(errorMessage, "errorMessage must not be null");
        this.totalDuration = Objects.requireNonNull(totalDuration, "totalDuration must not be null");
        this.objectMapper = new ObjectMapper();
        
        // Validate that error message is present when execution failed
        if (!success && !errorMessage.isPresent()) {
            throw new IllegalArgumentException("errorMessage must be present when success is false");
        }
        
        // Validate that error message is empty when execution succeeded
        if (success && errorMessage.isPresent()) {
            throw new IllegalArgumentException("errorMessage should not be present when success is true");
        }
    }
    
    /**
     * Creates a successful execution result.
     * 
     * @param workflowId the workflow identifier
     * @param executionId the execution identifier
     * @param finalAction the final action
     * @param documentState the final document state
     * @param trace the execution trace
     * @param totalDuration the total duration
     * @return a new successful ExecutionResult
     */
    public static ExecutionResult success(
            String workflowId,
            String executionId,
            String finalAction,
            JsonNode documentState,
            List<NodeExecution> trace,
            Duration totalDuration) {
        
        return new ExecutionResult(workflowId, executionId, finalAction, documentState, 
                                 trace, true, Optional.empty(), totalDuration);
    }
    
    /**
     * Creates a failed execution result.
     * 
     * @param workflowId the workflow identifier
     * @param executionId the execution identifier
     * @param finalAction the final action
     * @param documentState the final document state
     * @param trace the execution trace
     * @param errorMessage the error message (must not be null or empty)
     * @param totalDuration the total duration
     * @return a new failed ExecutionResult
     */
    public static ExecutionResult failure(
            String workflowId,
            String executionId,
            String finalAction,
            JsonNode documentState,
            List<NodeExecution> trace,
            String errorMessage,
            Duration totalDuration) {
        
        Objects.requireNonNull(errorMessage, "errorMessage must not be null");
        if (errorMessage.trim().isEmpty()) {
            throw new IllegalArgumentException("errorMessage must not be empty for failed execution");
        }
        
        return new ExecutionResult(workflowId, executionId, finalAction, documentState, 
                                 trace, false, Optional.of(errorMessage), totalDuration);
    }
    
    /**
     * Gets the workflow identifier.
     * 
     * @return the workflow ID
     */
    public String getWorkflowId() {
        return workflowId;
    }
    
    /**
     * Gets the execution identifier.
     * 
     * @return the execution ID
     */
    public String getExecutionId() {
        return executionId;
    }
    
    /**
     * Gets the final action that was taken.
     * 
     * @return the final action
     */
    public String getFinalAction() {
        return finalAction;
    }
    
    /**
     * Gets the final document state.
     * 
     * @return the document state
     */
    public JsonNode getDocumentState() {
        return documentState;
    }
    
    /**
     * Gets an immutable copy of the execution trace.
     * 
     * @return the trace
     */
    public List<NodeExecution> getTrace() {
        return trace;
    }
    
    /**
     * Gets the number of nodes executed.
     * 
     * @return the node execution count
     */
    public int getNodeCount() {
        return trace.size();
    }
    
    /**
     * Gets the number of successful node executions.
     * 
     * @return the successful node count
     */
    public int getSuccessCount() {
        return (int) trace.stream().filter(NodeExecution::isSuccess).count();
    }
    
    /**
     * Gets the number of failed node executions.
     * 
     * @return the failed node count
     */
    public int getFailureCount() {
        return (int) trace.stream().filter(NodeExecution::isFailure).count();
    }
    
    /**
     * Gets whether the overall execution was successful.
     * 
     * @return true if successful, false otherwise
     */
    public boolean isSuccess() {
        return success;
    }
    
    /**
     * Gets whether the overall execution failed.
     * 
     * @return true if failed, false otherwise
     */
    public boolean isFailure() {
        return !success;
    }
    
    /**
     * Gets the error message if the execution failed.
     * 
     * @return optional error message
     */
    public Optional<String> getErrorMessage() {
        return errorMessage;
    }
    
    /**
     * Gets the total execution duration.
     * 
     * @return the total duration
     */
    public Duration getTotalDuration() {
        return totalDuration;
    }
    
    /**
     * Gets the total duration in milliseconds.
     * 
     * @return duration in milliseconds
     */
    public long getTotalDurationMillis() {
        return totalDuration.toMillis();
    }
    
    /**
     * Gets the total duration in seconds.
     * 
     * @return duration in seconds
     */
    public long getTotalDurationSeconds() {
        return totalDuration.getSeconds();
    }
    
    /**
     * Gets a specific node execution by node ID.
     * 
     * @param nodeId the node identifier (must not be null)
     * @return the node execution if found, empty otherwise
     */
    public Optional<NodeExecution> getNodeExecutionById(String nodeId) {
        Objects.requireNonNull(nodeId, "nodeId must not be null");
        return trace.stream()
                .filter(exec -> exec.nodeId().equals(nodeId))
                .findFirst();
    }
    
    /**
     * Gets the first node execution in the trace.
     * 
     * @return optional first node execution
     */
    public Optional<NodeExecution> getFirstNodeExecution() {
        return trace.stream().findFirst();
    }
    
    /**
     * Gets the last node execution in the trace.
     * 
     * @return optional last node execution
     */
    public Optional<NodeExecution> getLastNodeExecution() {
        return trace.stream().reduce((first, second) -> second);
    }
    
    /**
     * Gets all failed node executions.
     * 
     * @return list of failed node executions
     */
    public List<NodeExecution> getFailedNodeExecutions() {
        return trace.stream()
                .filter(NodeExecution::isFailure)
                .collect(Collectors.toUnmodifiableList());
    }
    
    /**
     * Gets the maximum node execution duration.
     * 
     * @return the maximum duration, or empty if no executions
     */
    public Optional<Duration> getMaxNodeDuration() {
        return trace.stream()
                .map(NodeExecution::duration)
                .max(Duration::compareTo);
    }
    
    /**
     * Gets the minimum node execution duration.
     * 
     * @return the minimum duration, or empty if no executions
     */
    public Optional<Duration> getMinNodeDuration() {
        return trace.stream()
                .map(NodeExecution::duration)
                .min(Duration::compareTo);
    }
    
    /**
     * Gets the average node execution duration.
     * 
     * @return the average duration, or empty if no executions
     */
    public Optional<Duration> getAverageNodeDuration() {
        return trace.stream()
                .mapToLong(exec -> exec.duration().toMillis())
                .average()
                .stream()
                .mapToLong(Math::round)
                .mapToObj(Duration::ofMillis)
                .findFirst();
    }
    
    /**
     * Serializes this ExecutionResult to a JSON string.
     * 
     * @return the JSON representation
     * @throws RuntimeException if serialization fails
     */
    public String toJson() {
        try {
            ObjectNode result = objectMapper.createObjectNode();
            
            result.put("workflowId", workflowId);
            result.put("executionId", executionId);
            result.put("finalAction", finalAction);
            result.set("documentState", documentState);
            result.put("success", success);
            result.put("totalDurationMillis", totalDuration.toMillis());
            result.put("nodeCount", trace.size());
            result.put("successCount", getSuccessCount());
            result.put("failureCount", getFailureCount());
            
            if (errorMessage.isPresent()) {
                result.put("errorMessage", errorMessage.get());
            }
            
            // Add trace as array
            result.set("trace", objectMapper.valueToTree(trace));
            
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(result);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize ExecutionResult to JSON", e);
        }
    }
    
    /**
     * Deserializes an ExecutionResult from a JSON string.
     * 
     * @param json the JSON string (must not be null)
     * @param objectMapper the ObjectMapper to use (must not be null)
     * @return the deserialized ExecutionResult
     * @throws RuntimeException if deserialization fails
     */
    public static ExecutionResult fromJson(String json, ObjectMapper objectMapper) {
        Objects.requireNonNull(json, "json must not be null");
        Objects.requireNonNull(objectMapper, "objectMapper must not be null");
        
        try {
            JsonNode node = objectMapper.readTree(json);
            
            String workflowId = node.get("workflowId").asText();
            String executionId = node.get("executionId").asText();
            String finalAction = node.get("finalAction").asText();
            JsonNode documentState = node.get("documentState");
            boolean success = node.get("success").asBoolean();
            long durationMillis = node.get("totalDurationMillis").asLong();
            Duration totalDuration = Duration.ofMillis(durationMillis);
            
            // Parse trace
            List<NodeExecution> trace = objectMapper.convertValue(
                    node.get("trace"), 
                    objectMapper.getTypeFactory().constructCollectionType(List.class, NodeExecution.class)
            );
            
            // Parse error message if present
            Optional<String> errorMessage = Optional.empty();
            if (node.has("errorMessage")) {
                errorMessage = Optional.of(node.get("errorMessage").asText());
            }
            
            return new ExecutionResult(workflowId, executionId, finalAction, documentState, 
                                     trace, success, errorMessage, totalDuration);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize ExecutionResult from JSON", e);
        }
    }
    
    /**
     * Creates a summary string of this execution result.
     * 
     * @return a summary string
     */
    public String toSummary() {
        return String.format("ExecutionResult{workflowId='%s', executionId='%s', " +
                           "success=%s, nodes=%d, duration=%s}",
                           workflowId, executionId, success, trace.size(), totalDuration);
    }
    
    /**
     * Creates a detailed execution report.
     * 
     * @return a detailed report string
     */
    public String toDetailedReport() {
        StringBuilder report = new StringBuilder();
        
        report.append("=== Workflow Execution Report ===\n");
        report.append("Workflow ID: ").append(workflowId).append("\n");
        report.append("Execution ID: ").append(executionId).append("\n");
        report.append("Final Action: ").append(finalAction).append("\n");
        report.append("Status: ").append(success ? "SUCCESS" : "FAILED").append("\n");
        report.append("Total Duration: ").append(totalDuration).append("\n");
        report.append("Nodes Executed: ").append(trace.size()).append("\n");
        report.append("Successful: ").append(getSuccessCount()).append("\n");
        report.append("Failed: ").append(getFailureCount()).append("\n");
        
        if (errorMessage.isPresent()) {
            report.append("Error: ").append(errorMessage.get()).append("\n");
        }
        
        report.append("\n=== Node Execution Trace ===\n");
        for (int i = 0; i < trace.size(); i++) {
            NodeExecution exec = trace.get(i);
            report.append(String.format("%d. %s\n", i + 1, exec.toSummary()));
        }
        
        return report.toString();
    }
    
    /**
     * Validates an identifier string.
     * 
     * @param identifier the identifier to validate
     * @param fieldName the field name for error messages
     * @return the validated identifier
     * @throws IllegalArgumentException if validation fails
     */
    private static String validateIdentifier(String identifier, String fieldName) {
        Objects.requireNonNull(identifier, fieldName + " must not be null");
        if (identifier.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be empty");
        }
        return identifier;
    }
    
    /**
     * Validates a final action string.
     * 
     * @param action the action to validate
     * @return the validated action
     * @throws IllegalArgumentException if validation fails
     */
    private static String validateAction(String action) {
        Objects.requireNonNull(action, "finalAction must not be null");
        if (action.trim().isEmpty()) {
            throw new IllegalArgumentException("finalAction must not be empty");
        }
        return action;
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        
        ExecutionResult that = (ExecutionResult) obj;
        return Objects.equals(workflowId, that.workflowId) &&
               Objects.equals(executionId, that.executionId) &&
               Objects.equals(finalAction, that.finalAction) &&
               Objects.equals(documentState, that.documentState) &&
               Objects.equals(trace, that.trace) &&
               success == that.success &&
               Objects.equals(errorMessage, that.errorMessage) &&
               Objects.equals(totalDuration, that.totalDuration);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(workflowId, executionId, finalAction, documentState, trace, 
                           success, errorMessage, totalDuration);
    }
    
    @Override
    public String toString() {
        return String.format("ExecutionResult{workflowId='%s', executionId='%s', " +
                           "finalAction='%s', success=%s, nodes=%d, duration=%s, " +
                           "errorMessage=%s}",
                           workflowId, executionId, finalAction, success, trace.size(),
                           totalDuration, errorMessage.orElse("null"));
    }
}