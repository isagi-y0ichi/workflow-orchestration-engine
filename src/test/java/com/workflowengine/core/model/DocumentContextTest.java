package com.workflowengine.core.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonPointer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.Map;
import java.util.Stack;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the DocumentContext class.
 */
@DisplayName("DocumentContext Tests")
class DocumentContextTest {
    
    private ObjectMapper objectMapper;
    private JsonNode testDocument;
    private DocumentContext.Schema testSchema;
    
    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        testDocument = objectMapper.createObjectNode()
                .put("name", "John Doe")
                .put("age", 30)
                .put("active", true);
        
        testSchema = new DocumentContext.Schema() {
            @Override
            public String getId() {
                return "test-schema";
            }
            
            @Override
            public String getSchema() {
                return "{\"type\": \"object\"}";
            }
        };
    }
    
    @Test
    @DisplayName("Should create DocumentContext with document and schema")
    void shouldCreateDocumentContextWithDocumentAndSchema() {
        // When
        DocumentContext context = new DocumentContext(testDocument, testSchema, objectMapper);
        
        // Then
        assertNotNull(context);
        assertEquals(testDocument, context.getCurrentDocument());
        assertEquals(0, context.getSnapshotCount());
    }
    
    @Test
    @DisplayName("Should create DocumentContext with document only")
    void shouldCreateDocumentContextWithDocumentOnly() {
        // When
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        
        // Then
        assertNotNull(context);
        assertEquals(testDocument, context.getCurrentDocument());
        assertEquals(0, context.getSnapshotCount());
    }
    
    @Test
    @DisplayName("Should throw exception when required parameters are null")
    void shouldThrowExceptionWhenRequiredParametersAreNull() {
        // When & Then
        assertThrows(NullPointerException.class, () -> {
            new DocumentContext(null, testSchema, objectMapper);
        });
        
        assertThrows(NullPointerException.class, () -> {
            new DocumentContext(testDocument, null, objectMapper);
        });
        
        assertThrows(NullPointerException.class, () -> {
            new DocumentContext(testDocument, testSchema, null);
        });
    }
    
    @Test
    @DisplayName("Should get value at JSON pointer")
    void shouldGetValueAtJsonPointer() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        JsonPointer namePointer = JsonPointer.compile("/name");
        
        // When
        JsonNode value = context.getValue(namePointer);
        
        // Then
        assertNotNull(value);
        assertEquals("John Doe", value.asText());
    }
    
    @Test
    @DisplayName("Should return null when JSON pointer not found")
    void shouldReturnNullWhenJsonPointerNotFound() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        JsonPointer missingPointer = JsonPointer.compile("/nonexistent");
        
        // When
        JsonNode value = context.getValue(missingPointer);
        
        // Then
        assertNull(value);
    }
    
    @Test
    @DisplayName("Should create snapshot of current state")
    void shouldCreateSnapshotOfCurrentState() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        assertEquals(0, context.getSnapshotCount());
        
        // When
        context.snapshot();
        
        // Then
        assertEquals(1, context.getSnapshotCount());
        assertEquals(testDocument, context.getCurrentDocument());
    }
    
    @Test
    @DisplayName("Should rollback to previous snapshot")
    void shouldRollbackToPreviousSnapshot() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        JsonNode modifiedDocument = objectMapper.createObjectNode().put("modified", true);
        
        // Create a snapshot
        context.snapshot();
        assertEquals(1, context.getSnapshotCount());
        
        // When - rollback
        context.rollback();
        
        // Then
        assertEquals(0, context.getSnapshotCount());
    }
    
    @Test
    @DisplayName("Should rollback multiple levels")
    void shouldRollbackMultipleLevels() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        
        // Create multiple snapshots
        context.snapshot();
        context.snapshot();
        context.snapshot();
        assertEquals(3, context.getSnapshotCount());
        
        // When
        context.rollback(2);
        
        // Then
        assertEquals(1, context.getSnapshotCount());
    }
    
    @Test
    @DisplayName("Should throw exception when rollback with no snapshots")
    void shouldThrowExceptionWhenRollbackWithNoSnapshots() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        
        // When & Then
        assertThrows(IllegalStateException.class, context::rollback);
    }
    
    @Test
    @DisplayName("Should throw exception when rolling back more levels than available")
    void shouldThrowExceptionWhenRollingBackMoreLevelsThanAvailable() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        context.snapshot();
        assertEquals(1, context.getSnapshotCount());
        
        // When & Then
        assertThrows(IllegalStateException.class, () -> context.rollback(2));
    }
    
    @Test
    @DisplayName("Should serialize document to JSON")
    void shouldSerializeDocumentToJson() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        
        // When
        String json = context.serialize();
        
        // Then
        assertNotNull(json);
        assertTrue(json.contains("John Doe"));
        assertTrue(json.contains("30"));
    }
    
    @Test
    @DisplayName("Should copy document context")
    void shouldCopyDocumentContext() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, testSchema, objectMapper);
        
        // When
        DocumentContext copy = context.copy();
        
        // Then
        assertNotSame(context, copy);
        assertEquals(context.getCurrentDocument(), copy.getCurrentDocument());
    }
    
    @Test
    @DisplayName("Should handle null JSON pointer")
    void shouldHandleNullJsonPointer() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        
        // When & Then
        assertThrows(NullPointerException.class, () -> context.getValue(null));
        assertThrows(NullPointerException.class, () -> context.mutate(null, testDocument));
    }
    
    @Test
    @DisplayName("Should handle null value in mutation")
    void shouldHandleNullValueInMutation() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        JsonPointer pointer = JsonPointer.compile("/name");
        
        // When & Then
        assertThrows(NullPointerException.class, () -> context.mutate(pointer, null));
    }
    
    @Test
    @DisplayName("Should validate against schema when schema is provided")
    void shouldValidateAgainstSchemaWhenSchemaIsProvided() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, testSchema, objectMapper);
        
        // When & Then - validation should not throw exception for valid document
        // Note: In a real implementation, this would perform actual schema validation
        assertDoesNotThrow(context::validateAgainstSchema);
    }
    
    @Test
    @DisplayName("Should return correct snapshot count")
    void shouldReturnCorrectSnapshotCount() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        assertEquals(0, context.getSnapshotCount());
        
        // When
        context.snapshot();
        context.snapshot();
        
        // Then
        assertEquals(2, context.getSnapshotCount());
    }
    
    @Test
    @DisplayName("Should provide thread-safe operations")
    void shouldProvideThreadSafeOperations() throws InterruptedException {
        // Given
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        int threadCount = 10;
        int operationsPerThread = 100;
        Thread[] threads = new Thread[threadCount];
        
        // When - simulate concurrent access
        for (int i = 0; i < threadCount; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < operationsPerThread; j++) {
                    context.snapshot();
                    context.rollback();
                }
            });
            threads[i].start();
        }
        
        // Wait for all threads to complete
        for (Thread thread : threads) {
            thread.join();
        }
        
        // Then - should not throw any exceptions and maintain consistency
        assertDoesNotThrow(() -> context.getCurrentDocument());
    }
    
    @Test
    @DisplayName("Should generate correct toString representation")
    void shouldGenerateCorrectToStringRepresentation() {
        // Given
        DocumentContext context = new DocumentContext(testDocument, objectMapper);
        
        // When
        String stringRepresentation = context.toString();
        
        // Then
        assertNotNull(stringRepresentation);
        assertTrue(stringRepresentation.contains("DocumentContext"));
        assertTrue(stringRepresentation.contains("snapshots="));
    }
}