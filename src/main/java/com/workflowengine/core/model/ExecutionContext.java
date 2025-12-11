package com.workflowengine.core.model;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Context object that maintains the state of a workflow execution.
 * 
 * This class provides thread-safe access to execution state and allows controlled
 * mutations through the execution lifecycle. While immutable after construction
 * for most fields, it provides methods for adding node executions and updating
 * execution status.
 * 
 * @since 1.0.0
 */
public final class ExecutionContext {
    
    private final String workflowId;
    private final String executionId;
    private final DocumentContext documentContext;
    private final String currentNodeId;
    private final List<NodeExecution> nodeExecutions;
    private final Instant startTime;
    private final AtomicReference<Optional<Instant>> endTime;
    private final Map<String, Object> workflowMetadata;
    private final AtomicReference<ExecutionStatus> status;
    
    /**
     * Enum representing the possible execution states.
     */
    public enum ExecutionStatus {
        /** Workflow execution is currently running */
        RUNNING,
        /** Workflow execution completed successfully */
        COMPLETED,
        /** Workflow execution failed with an error */
        FAILED,
        /** Workflow execution was cancelled */
        CANCELLED
    }
    
    /**
     * Constructs a new ExecutionContext with the specified parameters.
     * 
     * @param workflowId the workflow identifier (must not be null or empty)
     * @param executionId the unique execution identifier (must not be null or empty)
     * @param documentContext the document context (must not be null)
     * @param currentNodeId the current node being executed (must not be null or empty)
     * @param workflowMetadata additional metadata for the workflow (must not be null)
     * @throws IllegalArgumentException if validation fails
     */
    public ExecutionContext(
            String workflowId,
            String executionId,
            DocumentContext documentContext,
            String currentNodeId,
            Map<String, Object> workflowMetadata) {
        
        this.workflowId = validateIdentifier(workflowId, "workflowId");
        this.executionId = validateIdentifier(executionId, "executionId");
        this.documentContext = Objects.requireNonNull(documentContext, "documentContext must not be null");
        this.currentNodeId = validateIdentifier(currentNodeId, "currentNodeId");
        this.workflowMetadata = Collections.unmodifiableMap(
                new HashMap<>(Objects.requireNonNull(workflowMetadata, "workflowMetadata must not be null")));
        
        this.nodeExecutions = new CopyOnWriteArrayList<>();
        this.startTime = Instant.now();
        this.endTime = new AtomicReference<>(Optional.empty());
        this.status = new AtomicReference<>(ExecutionStatus.RUNNING);
    }
    
    /**
     * Creates a new ExecutionContext with the current node ID.
     * 
     * @param workflowId the workflow identifier
     * @param executionId the execution identifier
     * @param documentContext the document context
     * @param currentNodeId the current node ID
     * @return a new ExecutionContext instance
     */
    public static ExecutionContext create(
            String workflowId,
            String executionId,
            DocumentContext documentContext,
            String currentNodeId) {
        
        return new ExecutionContext(workflowId, executionId, documentContext, currentNodeId, new HashMap<>());
    }
    
    /**
     * Creates a new ExecutionContext with additional metadata.
     * 
     * @param workflowId the workflow identifier
     * @param executionId the execution identifier
     * @param documentContext the document context
     * @param currentNodeId the current node ID
     * @param workflowMetadata additional metadata
     * @return a new ExecutionContext instance
     */
    public static ExecutionContext createWithMetadata(
            String workflowId,
            String executionId,
            DocumentContext documentContext,
            String currentNodeId,
            Map<String, Object> workflowMetadata) {
        
        return new ExecutionContext(workflowId, executionId, documentContext, currentNodeId, workflowMetadata);
    }
    
    /**
     * Adds a node execution to this context.
     * 
     * @param nodeExecution the node execution to add (must not be null)
     * @return this ExecutionContext for method chaining
     */
    public ExecutionContext addNodeExecution(NodeExecution nodeExecution) {
        Objects.requireNonNull(nodeExecution, "nodeExecution must not be null");
        nodeExecutions.add(nodeExecution);
        return this;
    }
    
    /**
     * Marks the execution as completed successfully.
     * 
     * @return this ExecutionContext for method chaining
     */
    public ExecutionContext complete() {
        return markCompleted(ExecutionStatus.COMPLETED, null);
    }
    
    /**
     * Marks the execution as failed with an error message.
     * 
     * @param errorMessage the error message (can be null)
     * @return this ExecutionContext for method chaining
     */
    public ExecutionContext fail(String errorMessage) {
        return markCompleted(ExecutionStatus.FAILED, errorMessage);
    }
    
    /**
     * Marks the execution as cancelled.
     * 
     * @return this ExecutionContext for method chaining
     */
    public ExecutionContext cancel() {
        return markCompleted(ExecutionStatus.CANCELLED, "Execution cancelled");
    }
    
    /**
     * Marks the execution as completed with the specified status.
     * 
     * @param status the final execution status
     * @param errorMessage optional error message
     * @return this ExecutionContext for method chaining
     */
    private ExecutionContext markCompleted(ExecutionStatus status, String errorMessage) {
        boolean updated = endTime.compareAndSet(Optional.empty(), Optional.of(Instant.now()));
        if (updated) {
            this.status.set(status);
        }
        return this;
    }
    
    /**
     * Gets the current document from the context.
     * 
     * @return the current document
     */
    public JsonNode getCurrentDocument() {
        return documentContext.getCurrentDocument();
    }
    
    /**
     * Gets a copy of the execution trace (list of node executions).
     * 
     * @return an immutable list of node executions
     */
    public List<NodeExecution> getTrace() {
        return Collections.unmodifiableList(new ArrayList<>(nodeExecutions));
    }
    
    /**
     * Gets a specific node execution by node ID.
     * 
     * @param nodeId the node identifier
     * @return the node execution if found, empty otherwise
     */
    public Optional<NodeExecution> getNodeExecutionById(String nodeId) {
        return nodeExecutions.stream()
                .filter(exec -> exec.nodeId().equals(nodeId))
                .findFirst();
    }
    
    /**
     * Checks if the execution is currently running.
     * 
     * @return true if running, false otherwise
     */
    public boolean isRunning() {
        return status.get() == ExecutionStatus.RUNNING && !isCompleted();
    }
    
    /**
     * Checks if the execution has completed (either successfully, failed, or cancelled).
     * 
     * @return true if completed, false otherwise
     */
    public boolean isCompleted() {
        return endTime.get().isPresent();
    }
    
    /**
     * Gets the elapsed duration from start to now (or end time if completed).
     * 
     * @return the elapsed duration
     */
    public Duration getElapsedDuration() {
        Instant end = endTime.get().orElse(Instant.now());
        return Duration.between(startTime, end);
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
     * Gets the current node identifier.
     * 
     * @return the current node ID
     */
    public String getCurrentNodeId() {
        return currentNodeId;
    }
    
    /**
     * Gets the start timestamp.
     * 
     * @return the start time
     */
    public Instant getStartTime() {
        return startTime;
    }
    
    /**
     * Gets the end timestamp if the execution has completed.
     * 
     * @return optional end time
     */
    public Optional<Instant> getEndTime() {
        return endTime.get();
    }
    
    /**
     * Gets the workflow metadata.
     * 
     * @return an unmodifiable map of metadata
     */
    public Map<String, Object> getWorkflowMetadata() {
        return workflowMetadata;
    }
    
    /**
     * Gets a specific metadata value.
     * 
     * @param key the metadata key
     * @return the metadata value, or null if not found
     */
    public Object getMetadata(String key) {
        return workflowMetadata.get(key);
    }
    
    /**
     * Gets the current execution status.
     * 
     * @return the execution status
     */
    public ExecutionStatus getStatus() {
        return status.get();
    }
    
    /**
     * Gets the number of node executions recorded.
     * 
     * @return the node execution count
     */
    public int getNodeExecutionCount() {
        return nodeExecutions.size();
    }
    
    /**
     * Gets the document context for this execution.
     * 
     * @return the document context
     */
    public DocumentContext getDocumentContext() {
        return documentContext;
    }
    
    /**
     * Creates an ExecutionResult from this context.
     * 
     * @return a new ExecutionResult
     */
    public ExecutionResult toExecutionResult() {
        return new ExecutionResult(
                workflowId,
                executionId,
                determineFinalAction(),
                documentContext.getCurrentDocument(),
                new ArrayList<>(nodeExecutions),
                status.get() == ExecutionStatus.COMPLETED,
                getErrorMessage(),
                getElapsedDuration()
        );
    }
    
    /**
     * Determines the final action based on execution status and node executions.
     * 
     * @return the final action string
     */
    private String determineFinalAction() {
        if (status.get() == ExecutionStatus.RUNNING) {
            return "IN_PROGRESS";
        }
        
        if (status.get() == ExecutionStatus.COMPLETED) {
            return "COMPLETED";
        }
        
        if (status.get() == ExecutionStatus.FAILED) {
            return "FAILED";
        }
        
        if (status.get() == ExecutionStatus.CANCELLED) {
            return "CANCELLED";
        }
        
        return "UNKNOWN";
    }
    
    /**
     * Gets the error message if the execution failed.
     * 
     * @return optional error message
     */
    private Optional<String> getErrorMessage() {
        if (status.get() == ExecutionStatus.FAILED) {
            // Find the last failed node execution
            List<NodeExecution> failedExecutions = nodeExecutions.stream()
                    .filter(NodeExecution::isFailure)
                    .toList();
            
            if (!failedExecutions.isEmpty()) {
                return failedExecutions.get(failedExecutions.size() - 1).getErrorMessage();
            }
        }
        return Optional.empty();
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
    
    @Override
    public String toString() {
        return String.format("ExecutionContext{workflowId='%s', executionId='%s', " +
                           "currentNodeId='%s', status=%s, nodeExecutions=%d, " +
                           "elapsedDuration=%s}",
                           workflowId, executionId, currentNodeId, status.get(),
                           nodeExecutions.size(), getElapsedDuration());
    }
}