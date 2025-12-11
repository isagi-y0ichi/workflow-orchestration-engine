package com.workflowengine.core.schema;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the InMemorySchemaRegistry class.
 */
@DisplayName("InMemorySchemaRegistry Tests")
class InMemorySchemaRegistryTest {
    
    private InMemorySchemaRegistry registry;
    private ObjectMapper objectMapper;
    
    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        registry = new InMemorySchemaRegistry(objectMapper);
    }
    
    @Test
    @DisplayName("Should create registry with valid parameters")
    void shouldCreateRegistryWithValidParameters() {
        // When
        InMemorySchemaRegistry registry = new InMemorySchemaRegistry(objectMapper, 10);
        
        // Then
        assertNotNull(registry);
        assertEquals(0, registry.getSchemaCount());
    }
    
    @Test
    @DisplayName("Should create registry with default capacity")
    void shouldCreateRegistryWithDefaultCapacity() {
        // When
        InMemorySchemaRegistry registry = new InMemorySchemaRegistry(objectMapper);
        
        // Then
        assertNotNull(registry);
        assertEquals(0, registry.getSchemaCount());
    }
    
    @Test
    @DisplayName("Should throw exception when required parameters are null")
    void shouldThrowExceptionWhenRequiredParametersAreNull() {
        // When & Then
        assertThrows(NullPointerException.class, () -> {
            new InMemorySchemaRegistry(null);
        });
    }
    
    @Test
    @DisplayName("Should throw exception when initial capacity is invalid")
    void shouldThrowExceptionWhenInitialCapacityIsInvalid() {
        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            new InMemorySchemaRegistry(objectMapper, 0);
        });
        
        assertThrows(IllegalArgumentException.class, () -> {
            new InMemorySchemaRegistry(objectMapper, -5);
        });
    }
    
    @Test
    @DisplayName("Should register schema successfully")
    void shouldRegisterSchemaSuccessfully() {
        // Given
        Schema schema = createTestSchema("schema-001", "1.0");
        
        // When
        boolean registered = registry.registerSchema(schema);
        
        // Then
        assertTrue(registered);
        assertEquals(1, registry.getSchemaCount());
        assertTrue(registry.hasSchema("schema-001"));
        assertTrue(registry.lookupSchema("schema-001").isPresent());
    }
    
    @Test
    @DisplayName("Should not register duplicate schema")
    void shouldNotRegisterDuplicateSchema() {
        // Given
        Schema schema = createTestSchema("schema-001", "1.0");
        registry.registerSchema(schema);
        
        // When
        boolean registered = registry.registerSchema(schema);
        
        // Then
        assertFalse(registered);
        assertEquals(1, registry.getSchemaCount());
    }
    
    @Test
    @DisplayName("Should register or update schema")
    void shouldRegisterOrUpdateSchema() {
        // Given
        Schema schema1 = createTestSchema("schema-001", "1.0");
        Schema schema2 = createTestSchema("schema-001", "2.0");
        
        // When
        Optional<Schema> previous1 = registry.registerOrUpdateSchema(schema1);
        Optional<Schema> previous2 = registry.registerOrUpdateSchema(schema2);
        
        // Then
        assertFalse(previous1.isPresent());
        assertTrue(previous2.isPresent());
        assertEquals("1.0", previous2.get().getVersion());
        assertEquals("2.0", registry.lookupSchema("schema-001").get().getVersion());
    }
    
    @Test
    @DisplayName("Should lookup schema by ID")
    void shouldLookupSchemaById() {
        // Given
        Schema schema = createTestSchema("schema-001", "1.0");
        registry.registerSchema(schema);
        
        // When
        Optional<Schema> found = registry.lookupSchema("schema-001");
        
        // Then
        assertTrue(found.isPresent());
        assertEquals("schema-001", found.get().getId());
        assertEquals("1.0", found.get().getVersion());
    }
    
    @Test
    @DisplayName("Should return empty when schema not found")
    void shouldReturnEmptyWhenSchemaNotFound() {
        // When
        Optional<Schema> found = registry.lookupSchema("nonexistent");
        
        // Then
        assertFalse(found.isPresent());
    }
    
    @Test
    @DisplayName("Should get all schemas")
    void shouldGetAllSchemas() {
        // Given
        registry.registerSchema(createTestSchema("schema-001", "1.0"));
        registry.registerSchema(createTestSchema("schema-002", "1.0"));
        registry.registerSchema(createTestSchema("schema-003", "2.0"));
        
        // When
        List<Schema> allSchemas = registry.getAllSchemas();
        
        // Then
        assertEquals(3, allSchemas.size());
    }
    
    @Test
    @DisplayName("Should check if schema exists")
    void shouldCheckIfSchemaExists() {
        // Given
        registry.registerSchema(createTestSchema("schema-001", "1.0"));
        
        // When & Then
        assertTrue(registry.hasSchema("schema-001"));
        assertFalse(registry.hasSchema("nonexistent"));
    }
    
    @Test
    @DisplayName("Should remove schema")
    void shouldRemoveSchema() {
        // Given
        Schema schema = createTestSchema("schema-001", "1.0");
        registry.registerSchema(schema);
        assertEquals(1, registry.getSchemaCount());
        
        // When
        Optional<Schema> removed = registry.removeSchema("schema-001");
        
        // Then
        assertTrue(removed.isPresent());
        assertEquals("schema-001", removed.get().getId());
        assertEquals(0, registry.getSchemaCount());
        assertFalse(registry.hasSchema("schema-001"));
    }
    
    @Test
    @DisplayName("Should return empty when removing nonexistent schema")
    void shouldReturnEmptyWhenRemovingNonexistentSchema() {
        // When
        Optional<Schema> removed = registry.removeSchema("nonexistent");
        
        // Then
        assertFalse(removed.isPresent());
    }
    
    @Test
    @DisplayName("Should clear all schemas")
    void shouldClearAllSchemas() {
        // Given
        registry.registerSchema(createTestSchema("schema-001", "1.0"));
        registry.registerSchema(createTestSchema("schema-002", "1.0"));
        assertEquals(2, registry.getSchemaCount());
        
        // When
        registry.clear();
        
        // Then
        assertEquals(0, registry.getSchemaCount());
    }
    
    @Test
    @DisplayName("Should provide cache statistics")
    void shouldProvideCacheStatistics() {
        // Given
        registry.registerSchema(createTestSchema("schema-001", "1.0"));
        registry.lookupSchema("schema-001"); // hit
        registry.lookupSchema("nonexistent"); // miss
        
        // When
        InMemorySchemaRegistry.CacheStats stats = registry.getCacheStats();
        
        // Then
        assertEquals(1, stats.totalSchemas());
        assertEquals(1, stats.cacheHits());
        assertEquals(1, stats.cacheMisses());
        assertEquals(0.5, stats.hitRate(), 0.01);
    }
    
    @Test
    @DisplayName("Should throw exception for invalid schema ID")
    void shouldThrowExceptionForInvalidSchemaId() {
        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            registry.lookupSchema("");
        });
        
        assertThrows(IllegalArgumentException.class, () -> {
            registry.lookupSchema("   ");
        });
        
        assertThrows(IllegalArgumentException.class, () -> {
            registry.removeSchema("");
        });
    }
    
    @Test
    @DisplayName("Should throw exception for null schema")
    void shouldThrowExceptionForNullSchema() {
        // When & Then
        assertThrows(NullPointerException.class, () -> {
            registry.registerSchema(null);
        });
        
        assertThrows(NullPointerException.class, () -> {
            registry.registerOrUpdateSchema(null);
        });
    }
    
    @Test
    @DisplayName("Should validate schema content")
    void shouldValidateSchemaContent() {
        // Given
        Schema schemaWithInvalidJson = new Schema() {
            @Override
            public String getId() {
                return "invalid-schema";
            }
            
            @Override
            public String getSchema() {
                return "invalid json content";
            }
            
            @Override
            public String getVersion() {
                return "1.0";
            }
            
            @Override
            public java.time.Instant getCreatedAt() {
                return java.time.Instant.now();
            }
            
            @Override
            public java.time.Instant getUpdatedAt() {
                return java.time.Instant.now();
            }
            
            @Override
            public String getDescription() {
                return "Invalid schema";
            }
            
            @Override
            public boolean isCompatibleWith(Schema other) {
                return false;
            }
            
            @Override
            public Schema update(String newSchemaContent) {
                return this;
            }
        };
        
        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            registry.registerSchema(schemaWithInvalidJson);
        });
    }
    
    @Test
    @DisplayName("Should provide schema snapshot")
    void shouldProvideSchemaSnapshot() {
        // Given
        registry.registerSchema(createTestSchema("schema-001", "1.0"));
        registry.registerSchema(createTestSchema("schema-002", "2.0"));
        
        // When
        java.util.Map<String, Schema> snapshot = registry.getSchemaSnapshot();
        
        // Then
        assertEquals(2, snapshot.size());
        assertTrue(snapshot.containsKey("schema-001"));
        assertTrue(snapshot.containsKey("schema-002"));
    }
    
    @Test
    @DisplayName("Should reset cache statistics")
    void shouldResetCacheStatistics() {
        // Given
        registry.registerSchema(createTestSchema("schema-001", "1.0"));
        registry.lookupSchema("schema-001");
        registry.lookupSchema("nonexistent");
        
        InMemorySchemaRegistry.CacheStats initialStats = registry.getCacheStats();
        assertTrue(initialStats.cacheHits() > 0 || initialStats.cacheMisses() > 0);
        
        // When
        registry.resetCacheStats();
        
        // Then
        InMemorySchemaRegistry.CacheStats resetStats = registry.getCacheStats();
        assertEquals(0, resetStats.cacheHits());
        assertEquals(0, resetStats.cacheMisses());
    }
    
    @Test
    @DisplayName("Should generate correct toString representation")
    void shouldGenerateCorrectToStringRepresentation() {
        // Given
        registry.registerSchema(createTestSchema("schema-001", "1.0"));
        
        // When
        String stringRepresentation = registry.toString();
        
        // Then
        assertNotNull(stringRepresentation);
        assertTrue(stringRepresentation.contains("InMemorySchemaRegistry"));
        assertTrue(stringRepresentation.contains("schemas=1"));
    }
    
    @Test
    @DisplayName("Should create schema using builder")
    void shouldCreateSchemaUsingBuilder() {
        // When
        Schema schema = InMemorySchemaRegistry.newBuilder()
                .id("builder-schema")
                .version("1.0")
                .description("Builder created schema")
                .schema("{\"type\": \"object\"}")
                .build();
        
        // Then
        assertEquals("builder-schema", schema.getId());
        assertEquals("1.0", schema.getVersion());
        assertEquals("Builder created schema", schema.getDescription());
    }
    
    @Test
    @DisplayName("Should handle concurrent access safely")
    void shouldHandleConcurrentAccessSafely() throws InterruptedException {
        // Given
        int threadCount = 10;
        int operationsPerThread = 100;
        Thread[] threads = new Thread[threadCount];
        
        // When - simulate concurrent access
        for (int i = 0; i < threadCount; i++) {
            final String threadId = "thread-" + i;
            threads[i] = new Thread(() -> {
                for (int j = 0; j < operationsPerThread; j++) {
                    String schemaId = threadId + "-schema-" + j;
                    registry.registerSchema(createTestSchema(schemaId, "1.0"));
                    registry.lookupSchema(schemaId);
                }
            });
            threads[i].start();
        }
        
        // Wait for all threads to complete
        for (Thread thread : threads) {
            thread.join();
        }
        
        // Then - should not throw any exceptions and maintain consistency
        assertDoesNotThrow(() -> registry.getSchemaCount());
        assertTrue(registry.getSchemaCount() > 0);
    }
    
    private Schema createTestSchema(String id, String version) {
        return new Schema() {
            @Override
            public String getId() {
                return id;
            }
            
            @Override
            public String getSchema() {
                return String.format("{\"$id\": \"%s\", \"type\": \"object\", \"version\": \"%s\"}", id, version);
            }
            
            @Override
            public String getVersion() {
                return version;
            }
            
            @Override
            public java.time.Instant getCreatedAt() {
                return java.time.Instant.now();
            }
            
            @Override
            public java.time.Instant getUpdatedAt() {
                return java.time.Instant.now();
            }
            
            @Override
            public String getDescription() {
                return "Test schema " + id;
            }
            
            @Override
            public boolean isCompatibleWith(Schema other) {
                return other != null && getId().equals(other.getId()) && getVersion().equals(other.getVersion());
            }
            
            @Override
            public Schema update(String newSchemaContent) {
                return new Schema() {
                    @Override
                    public String getId() {
                        return id;
                    }
                    
                    @Override
                    public String getSchema() {
                        return newSchemaContent;
                    }
                    
                    @Override
                    public String getVersion() {
                        return version;
                    }
                    
                    @Override
                    public java.time.Instant getCreatedAt() {
                        return java.time.Instant.now();
                    }
                    
                    @Override
                    public java.time.Instant getUpdatedAt() {
                        return java.time.Instant.now();
                    }
                    
                    @Override
                    public String getDescription() {
                        return "Updated test schema " + id;
                    }
                    
                    @Override
                    public boolean isCompatibleWith(Schema other) {
                        return other != null && getId().equals(other.getId()) && getVersion().equals(other.getVersion());
                    }
                    
                    @Override
                    public Schema update(String content) {
                        return this;
                    }
                };
            }
        };
    }
}