package com.workflowengine.core.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Represents metadata about a workflow definition.
 * 
 * This class contains all the static information about a workflow that doesn't change
 * during execution, such as workflow identity, version, structure, and timestamps.
 * 
 * @since 1.0.0
 */
public final class WorkflowMetadata {
    
    private final String workflowId;
    private final String version;
    private final String description;
    private final String startNodeId;
    private final List<String> terminalNodeIds;
    private final Instant createdAt;
    private final Instant updatedAt;
    
    /**
     * Constructs a new WorkflowMetadata instance.
     * 
     * @param workflowId the unique identifier for this workflow (must not be null or empty)
     * @param version the version of this workflow (must not be null or empty)
     * @param description a description of what this workflow does (must not be null)
     * @param startNodeId the identifier of the starting node (must not be null or empty)
     * @param terminalNodeIds the list of terminal node identifiers (must not be null, 
     *                         but can be empty)
     * @param createdAt the creation timestamp (must not be null)
     * @param updatedAt the last update timestamp (must not be null)
     * @throws IllegalArgumentException if any validation fails
     */
    public WorkflowMetadata(
            String workflowId,
            String version,
            String description,
            String startNodeId,
            List<String> terminalNodeIds,
            Instant createdAt,
            Instant updatedAt) {
        
        // Validate required fields
        this.workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        if (workflowId.trim().isEmpty()) {
            throw new IllegalArgumentException("workflowId must not be empty");
        }
        
        this.version = Objects.requireNonNull(version, "version must not be null");
        if (version.trim().isEmpty()) {
            throw new IllegalArgumentException("version must not be empty");
        }
        
        this.description = Objects.requireNonNull(description, "description must not be null");
        this.startNodeId = Objects.requireNonNull(startNodeId, "startNodeId must not be null");
        if (startNodeId.trim().isEmpty()) {
            throw new IllegalArgumentException("startNodeId must not be empty");
        }
        
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        
        // Validate timestamps
        if (updatedAt.isBefore(createdAt)) {
            throw new IllegalArgumentException("updatedAt must not be before createdAt");
        }
        
        // Create defensive copy of terminal nodes list
        this.terminalNodeIds = Collections.unmodifiableList(
                new ArrayList<>(Objects.requireNonNull(terminalNodeIds, "terminalNodeIds must not be null")));
        
        // Validate terminal nodes
        for (String nodeId : this.terminalNodeIds) {
            if (nodeId == null || nodeId.trim().isEmpty()) {
                throw new IllegalArgumentException("terminalNodeIds must not contain null or empty entries");
            }
        }
    }
    
    /**
     * Returns the workflow identifier.
     * 
     * @return the workflow ID
     */
    public String getWorkflowId() {
        return workflowId;
    }
    
    /**
     * Returns the workflow version.
     * 
     * @return the version
     */
    public String getVersion() {
        return version;
    }
    
    /**
     * Returns the workflow description.
     * 
     * @return the description
     */
    public String getDescription() {
        return description;
    }
    
    /**
     * Returns the starting node identifier.
     * 
     * @return the start node ID
     */
    public String getStartNodeId() {
        return startNodeId;
    }
    
    /**
     * Returns an unmodifiable list of terminal node identifiers.
     * 
     * @return the list of terminal node IDs
     */
    public List<String> getTerminalNodeIds() {
        return terminalNodeIds;
    }
    
    /**
     * Returns the creation timestamp.
     * 
     * @return the creation time
     */
    public Instant getCreatedAt() {
        return createdAt;
    }
    
    /**
     * Returns the last update timestamp.
     * 
     * @return the update time
     */
    public Instant getUpdatedAt() {
        return updatedAt;
    }
    
    /**
     * Returns whether this is a terminal node (i.e., has no outgoing edges).
     * 
     * @param nodeId the node identifier to check
     * @return true if the node is a terminal node, false otherwise
     */
    public boolean isTerminalNode(String nodeId) {
        return terminalNodeIds.contains(nodeId);
    }
    
    /**
     * Returns whether this node ID exists in the workflow.
     * This is a basic check - in a full implementation, this would validate
     * against the actual workflow graph.
     * 
     * @param nodeId the node identifier to check
     * @return true if the node might exist, false otherwise
     */
    public boolean hasNode(String nodeId) {
        if (nodeId == null || nodeId.trim().isEmpty()) {
            return false;
        }
        
        // Basic validation - in real implementation, would check against workflow structure
        return nodeId.equals(startNodeId) || terminalNodeIds.contains(nodeId);
    }
    
    /**
     * Creates a display string for this workflow metadata.
     * 
     * @return a formatted string representation
     */
    public String toDisplayString() {
        return String.format("Workflow '%s' (v%s) - %s. Start: %s, Terminals: %s",
                           workflowId, version, description, startNodeId, terminalNodeIds);
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        
        WorkflowMetadata that = (WorkflowMetadata) obj;
        return Objects.equals(workflowId, that.workflowId) &&
               Objects.equals(version, that.version);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(workflowId, version);
    }
    
    @Override
    public String toString() {
        return String.format("WorkflowMetadata{workflowId='%s', version='%s', description='%s', " +
                           "startNodeId='%s', terminalNodeIds=%s, createdAt=%s, updatedAt=%s}",
                           workflowId, version, description, startNodeId, 
                           terminalNodeIds, createdAt, updatedAt);
    }
}