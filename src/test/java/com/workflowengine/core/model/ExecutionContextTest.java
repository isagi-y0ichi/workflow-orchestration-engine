package com.workflowengine.core.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the ExecutionContext class.
 */
@DisplayName("ExecutionContext Tests")
class ExecutionContextTest {
    
    private ObjectMapper objectMapper;
    private JsonNode testDocument;
    private DocumentContext documentContext;
    private Map<String, Object> workflowMetadata;
    
    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        testDocument = objectMapper.createObjectNode()
                .put("name", "John Doe")
                .put("age", 30)
                .put("active", true);
        
        documentContext = new DocumentContext(testDocument, objectMapper);
        workflowMetadata = Map.of("userId", "user-123", "priority", "high");
    }
    
    @Test
    @DisplayName("Should create ExecutionContext with valid parameters")
    void shouldCreateExecutionContextWithValidParameters() {
        // Given
        String workflowId = "workflow-001";
        String executionId = "exec-001";
        String currentNodeId = "node-001";
        
        // When
        ExecutionContext context = new ExecutionContext(workflowId, executionId, documentContext, currentNodeId, workflowMetadata);
        
        // Then
        assertEquals(workflowId, context.getWorkflowId());
        assertEquals(executionId, context.getExecutionId());
        assertEquals(currentNodeId, context.getCurrentNodeId());
        assertEquals(documentContext, context.getDocumentContext());
        assertEquals(workflowMetadata, context.getWorkflowMetadata());
        assertTrue(context.isRunning());
        assertFalse(context.isCompleted());
        assertEquals(0, context.getNodeExecutionCount());
    }
    
    @Test
    @DisplayName("Should create ExecutionContext using factory method")
    void shouldCreateExecutionContextUsingFactoryMethod() {
        // Given
        String workflowId = "workflow-001";
        String executionId = "exec-001";
        String currentNodeId = "node-001";
        
        // When
        ExecutionContext context = ExecutionContext.create(workflowId, executionId, documentContext, currentNodeId);
        
        // Then
        assertEquals(workflowId, context.getWorkflowId());
        assertEquals(executionId, context.getExecutionId());
        assertEquals(currentNodeId, context.getCurrentNodeId());
        assertTrue(context.getWorkflowMetadata().isEmpty());
    }
    
    @Test
    @DisplayName("Should create ExecutionContext with metadata using factory method")
    void shouldCreateExecutionContextWithMetadataUsingFactoryMethod() {
        // Given
        String workflowId = "workflow-001";
        String executionId = "exec-001";
        String currentNodeId = "node-001";
        Map<String, Object> metadata = Map.of("key", "value");
        
        // When
        ExecutionContext context = ExecutionContext.createWithMetadata(workflowId, executionId, documentContext, currentNodeId, metadata);
        
        // Then
        assertEquals(workflowId, context.getWorkflowId());
        assertEquals(executionId, context.getExecutionId());
        assertEquals(currentNodeId, context.getCurrentNodeId());
        assertEquals(metadata, context.getWorkflowMetadata());
    }
    
    @Test
    @DisplayName("Should throw exception when required parameters are null or empty")
    void shouldThrowExceptionWhenRequiredParametersAreNullOrEmpty() {
        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            new ExecutionContext("", "exec-001", documentContext, "node-001", workflowMetadata);
        });
        
        assertThrows(IllegalArgumentException.class, () -> {
            new ExecutionContext("workflow-001", "", documentContext, "node-001", workflowMetadata);
        });
        
        assertThrows(IllegalArgumentException.class, () -> {
            new ExecutionContext("workflow-001", "exec-001", documentContext, "", workflowMetadata);
        });
        
        assertThrows(NullPointerException.class, () -> {
            new ExecutionContext("workflow-001", "exec-001", null, "node-001", workflowMetadata);
        });
        
        assertThrows(NullPointerException.class, () -> {
            new ExecutionContext("workflow-001", "exec-001", documentContext, "node-001", null);
        });
    }
    
    @Test
    @DisplayName("Should add node execution to context")
    void shouldAddNodeExecutionToContext() {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        assertEquals(0, context.getNodeExecutionCount());
        
        NodeExecution execution = NodeExecution.success("node-001", "enricher", Instant.now(), Instant.now(), "node-002");
        
        // When
        context.addNodeExecution(execution);
        
        // Then
        assertEquals(1, context.getNodeExecutionCount());
        assertTrue(context.getTrace().contains(execution));
    }
    
    @Test
    @DisplayName("Should complete execution successfully")
    void shouldCompleteExecutionSuccessfully() {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        assertTrue(context.isRunning());
        assertFalse(context.isCompleted());
        
        // When
        context.complete();
        
        // Then
        assertFalse(context.isRunning());
        assertTrue(context.isCompleted());
        assertEquals(ExecutionContext.ExecutionStatus.COMPLETED, context.getStatus());
        assertTrue(context.getEndTime().isPresent());
    }
    
    @Test
    @DisplayName("Should fail execution with error message")
    void shouldFailExecutionWithErrorMessage() {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        String errorMessage = "Database connection failed";
        
        // When
        context.fail(errorMessage);
        
        // Then
        assertFalse(context.isRunning());
        assertTrue(context.isCompleted());
        assertEquals(ExecutionContext.ExecutionStatus.FAILED, context.getStatus());
        assertTrue(context.getEndTime().isPresent());
    }
    
    @Test
    @DisplayName("Should cancel execution")
    void shouldCancelExecution() {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        
        // When
        context.cancel();
        
        // Then
        assertFalse(context.isRunning());
        assertTrue(context.isCompleted());
        assertEquals(ExecutionContext.ExecutionStatus.CANCELLED, context.getStatus());
        assertTrue(context.getEndTime().isPresent());
    }
    
    @Test
    @DisplayName("Should get elapsed duration")
    void shouldGetElapsedDuration() {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        Instant startTime = context.getStartTime();
        
        // When
        Duration elapsed = context.getElapsedDuration();
        
        // Then
        assertTrue(elapsed.toMillis() >= 0);
        assertTrue(elapsed.isZero() || elapsed.isPositive());
    }
    
    @Test
    @DisplayName("Should get elapsed duration after completion")
    void shouldGetElapsedDurationAfterCompletion() {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        
        // When
        context.complete();
        Duration elapsed = context.getElapsedDuration();
        
        // Then
        assertTrue(elapsed.toMillis() >= 0);
    }
    
    @Test
    @DisplayName("Should get current document from context")
    void shouldGetCurrentDocumentFromContext() {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        
        // When
        JsonNode currentDocument = context.getCurrentDocument();
        
        // Then
        assertNotNull(currentDocument);
        assertEquals(testDocument, currentDocument);
    }
    
    @Test
    @DisplayName("Should get execution trace")
    void shouldGetExecutionTrace() {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        NodeExecution execution1 = NodeExecution.success("node-001", "enricher", Instant.now(), Instant.now(), "node-002");
        NodeExecution execution2 = NodeExecution.success("node-002", "transformer", Instant.now(), Instant.now(), "node-003");
        
        context.addNodeExecution(execution1);
        context.addNodeExecution(execution2);
        
        // When
        List<NodeExecution> trace = context.getTrace();
        
        // Then
        assertEquals(2, trace.size());
        assertTrue(trace.contains(execution1));
        assertTrue(trace.contains(execution2));
        assertTrue(trace.get(0) == execution1); // Should be the same instance
        assertTrue(trace.get(1) == execution2);
    }
    
    @Test
    @DisplayName("Should get node execution by ID")
    void shouldGetNodeExecutionById() {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        NodeExecution execution1 = NodeExecution.success("node-001", "enricher", Instant.now(), Instant.now(), "node-002");
        NodeExecution execution2 = NodeExecution.success("node-002", "transformer", Instant.now(), Instant.now(), "node-003");
        
        context.addNodeExecution(execution1);
        context.addNodeExecution(execution2);
        
        // When
        Optional<NodeExecution> found = context.getNodeExecutionById("node-002");
        
        // Then
        assertTrue(found.isPresent());
        assertEquals("node-002", found.get().nodeId());
    }
    
    @Test
    @DisplayName("Should return empty when node execution not found")
    void shouldReturnEmptyWhenNodeExecutionNotFound() {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        NodeExecution execution1 = NodeExecution.success("node-001", "enricher", Instant.now(), Instant.now(), "node-002");
        context.addNodeExecution(execution1);
        
        // When
        Optional<NodeExecution> found = context.getNodeExecutionById("nonexistent");
        
        // Then
        assertFalse(found.isPresent());
    }
    
    @Test
    @DisplayName("Should get workflow metadata")
    void shouldGetWorkflowMetadata() {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        
        // When
        Map<String, Object> metadata = context.getWorkflowMetadata();
        
        // Then
        assertNotNull(metadata);
        assertTrue(metadata.isEmpty());
    }
    
    @Test
    @DisplayName("Should get specific metadata value")
    void shouldGetSpecificMetadataValue() {
        // Given
        ExecutionContext context = ExecutionContext.createWithMetadata("workflow-001", "exec-001", documentContext, "node-001", workflowMetadata);
        
        // When
        Object userId = context.getMetadata("userId");
        Object priority = context.getMetadata("priority");
        Object nonexistent = context.getMetadata("nonexistent");
        
        // Then
        assertEquals("user-123", userId);
        assertEquals("high", priority);
        assertNull(nonexistent);
    }
    
    @Test
    @DisplayName("Should create execution result from context")
    void shouldCreateExecutionResultFromContext() {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        NodeExecution execution = NodeExecution.success("node-001", "enricher", Instant.now(), Instant.now(), "node-002");
        context.addNodeExecution(execution);
        context.complete();
        
        // When
        ExecutionResult result = context.toExecutionResult();
        
        // Then
        assertNotNull(result);
        assertEquals("workflow-001", result.getWorkflowId());
        assertEquals("exec-001", result.getExecutionId());
        assertTrue(result.isSuccess());
        assertEquals(1, result.getNodeCount());
    }
    
    @Test
    @DisplayName("Should preserve workflow metadata immutability")
    void shouldPreserveWorkflowMetadataImmutability() {
        // Given
        Map<String, Object> originalMetadata = new HashMap<>(workflowMetadata);
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001", workflowMetadata);
        
        // When
        Map<String, Object> retrievedMetadata = context.getWorkflowMetadata();
        
        // Then
        // Should return an unmodifiable map
        assertThrows(UnsupportedOperationException.class, () -> {
            retrievedMetadata.put("newKey", "newValue");
        });
        
        // Original metadata should remain unchanged
        assertEquals(originalMetadata, workflowMetadata);
    }
    
    @Test
    @DisplayName("Should handle concurrent node execution additions")
    void shouldHandleConcurrentNodeExecutionAdditions() throws InterruptedException {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        int threadCount = 5;
        Thread[] threads = new Thread[threadCount];
        
        // When - simulate concurrent additions
        for (int i = 0; i < threadCount; i++) {
            final String nodeId = "node-" + i;
            threads[i] = new Thread(() -> {
                NodeExecution execution = NodeExecution.success(nodeId, "enricher", Instant.now(), Instant.now(), null);
                context.addNodeExecution(execution);
            });
            threads[i].start();
        }
        
        // Wait for all threads to complete
        for (Thread thread : threads) {
            thread.join();
        }
        
        // Then
        assertEquals(threadCount, context.getNodeExecutionCount());
    }
    
    @Test
    @DisplayName("Should generate correct toString representation")
    void shouldGenerateCorrectToStringRepresentation() {
        // Given
        ExecutionContext context = ExecutionContext.create("workflow-001", "exec-001", documentContext, "node-001");
        
        // When
        String stringRepresentation = context.toString();
        
        // Then
        assertNotNull(stringRepresentation);
        assertTrue(stringRepresentation.contains("workflowId='workflow-001'"));
        assertTrue(stringRepresentation.contains("executionId='exec-001'"));
        assertTrue(stringRepresentation.contains("currentNodeId='node-001'"));
        assertTrue(stringRepresentation.contains("status=RUNNING"));
    }
}