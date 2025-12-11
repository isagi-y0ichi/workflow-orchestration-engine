package com.workflowengine.core.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Record representing the execution of a single node in a workflow.
 * 
 * This immutable record captures all relevant information about a node execution,
 * including timing, success/failure status, and execution metadata.
 * 
 * @param nodeId the unique identifier of the node being executed
 * @param startTime the timestamp when the node execution started
 * @param endTime the timestamp when the node execution completed
 * @param success whether the node execution was successful
 * @param nextNodeId the identifier of the next node to execute, if any
 * @param errorMessage optional error message if the execution failed
 * @param enricherName the name of the enricher used for this node
 * @param duration the total duration of the node execution
 */
public record NodeExecution(
        String nodeId,
        Instant startTime,
        Instant endTime,
        boolean success,
        String nextNodeId,
        Optional<String> errorMessage,
        String enricherName,
        Duration duration
) {
    
    /**
     * Constructs a new NodeExecution.
     * 
     * @param nodeId the unique identifier of the node (must not be null or empty)
     * @param startTime the start time (must not be null)
     * @param endTime the end time (must not be null and must be after startTime)
     * @param success whether the execution was successful
     * @param nextNodeId the next node ID (can be null)
     * @param errorMessage optional error message (can be null)
     * @param enricherName the enricher name (must not be null or empty)
     * @param duration the execution duration (must not be null)
     * @throws IllegalArgumentException if any validation fails
     */
    public NodeExecution {
        Objects.requireNonNull(nodeId, "nodeId must not be null");
        if (nodeId.trim().isEmpty()) {
            throw new IllegalArgumentException("nodeId must not be empty");
        }
        
        Objects.requireNonNull(startTime, "startTime must not be null");
        Objects.requireNonNull(endTime, "endTime must not be null");
        Objects.requireNonNull(enricherName, "enricherName must not be null");
        if (enricherName.trim().isEmpty()) {
            throw new IllegalArgumentException("enricherName must not be empty");
        }
        Objects.requireNonNull(duration, "duration must not be null");
        
        if (endTime.isBefore(startTime)) {
            throw new IllegalArgumentException("endTime must not be before startTime");
        }
        
        if (!success && (errorMessage == null || errorMessage.trim().isEmpty())) {
            throw new IllegalArgumentException("errorMessage must be provided when success is false");
        }
        
        errorMessage = Optional.ofNullable(errorMessage)
                .filter(msg -> !msg.trim().isEmpty());
    }
    
    /**
     * Creates a successful node execution.
     * 
     * @param nodeId the node identifier
     * @param enricherName the enricher name
     * @param startTime the start time
     * @param endTime the end time
     * @param nextNodeId the next node ID (can be null)
     * @return a new successful NodeExecution
     */
    public static NodeExecution success(
            String nodeId,
            String enricherName,
            Instant startTime,
            Instant endTime,
            String nextNodeId) {
        
        Duration duration = Duration.between(startTime, endTime);
        return new NodeExecution(nodeId, startTime, endTime, true, 
                                nextNodeId, null, enricherName, duration);
    }
    
    /**
     * Creates a failed node execution.
     * 
     * @param nodeId the node identifier
     * @param enricherName the enricher name
     * @param startTime the start time
     * @param endTime the end time
     * @param errorMessage the error message (must not be null or empty)
     * @return a new failed NodeExecution
     */
    public static NodeExecution failure(
            String nodeId,
            String enricherName,
            Instant startTime,
            Instant endTime,
            String errorMessage) {
        
        Duration duration = Duration.between(startTime, endTime);
        return new NodeExecution(nodeId, startTime, endTime, false, 
                                null, errorMessage, enricherName, duration);
    }
    
    /**
     * Returns true if this execution was successful.
     * 
     * @return true if successful, false otherwise
     */
    public boolean isSuccess() {
        return success;
    }
    
    /**
     * Returns true if this execution failed.
     * 
     * @return true if failed, false otherwise
     */
    public boolean isFailure() {
        return !success;
    }
    
    /**
     * Returns the next node ID if this execution was successful and there's a next node.
     * 
     * @return optional next node ID
     */
    public Optional<String> getNextNodeId() {
        return Optional.ofNullable(nextNodeId);
    }
    
    /**
     * Returns the error message if this execution failed.
     * 
     * @return optional error message
     */
    public Optional<String> getErrorMessage() {
        return errorMessage;
    }
    
    /**
     * Returns the duration in milliseconds.
     * 
     * @return duration in milliseconds
     */
    public long getDurationMillis() {
        return duration.toMillis();
    }
    
    /**
     * Returns the duration in seconds.
     * 
     * @return duration in seconds
     */
    public long getDurationSeconds() {
        return duration.getSeconds();
    }
    
    /**
     * Creates a summary string representation of this node execution.
     * 
     * @return a summary string
     */
    public String toSummary() {
        return String.format("NodeExecution{nodeId='%s', success=%s, duration=%dms, enricher='%s'}",
                           nodeId, success, duration.toMillis(), enricherName);
    }
    
    @Override
    public String toString() {
        return String.format("NodeExecution{nodeId='%s', startTime=%s, endTime=%s, success=%s, " +
                           "nextNodeId='%s', errorMessage=%s, enricherName='%s', duration=%s}",
                           nodeId, startTime, endTime, success, nextNodeId, 
                           errorMessage.orElse("null"), enricherName, duration);
    }
}