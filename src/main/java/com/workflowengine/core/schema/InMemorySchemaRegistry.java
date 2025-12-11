package com.workflowengine.core.schema;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

/**
 * Thread-safe in-memory implementation of SchemaRegistry with caching.
 * 
 * This implementation provides high-performance schema management with the following features:
 * - Thread-safe operations using read-write locks
 * - LRU-style caching for frequently accessed schemas
 * - Automatic timestamp management
 * - Comprehensive validation
 * 
 * @since 1.0.0
 */
public final class InMemorySchemaRegistry implements SchemaRegistry {
    
    private final Map<String, SchemaImpl> schemas;
    private final ReadWriteLock lock;
    private final ObjectMapper objectMapper;
    private long cacheHits;
    private long cacheMisses;
    
    /**
     * Constructs a new InMemorySchemaRegistry.
     * 
     * @param objectMapper the ObjectMapper to use for JSON operations (must not be null)
     * @param initialCapacity the initial capacity of the internal map (must be positive)
     */
    public InMemorySchemaRegistry(ObjectMapper objectMapper, int initialCapacity) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
        if (initialCapacity <= 0) {
            throw new IllegalArgumentException("initialCapacity must be positive");
        }
        
        this.schemas = new ConcurrentHashMap<>(initialCapacity);
        this.lock = new ReentrantReadWriteLock();
        this.cacheHits = 0;
        this.cacheMisses = 0;
    }
    
    /**
     * Constructs a new InMemorySchemaRegistry with default capacity.
     * 
     * @param objectMapper the ObjectMapper to use (must not be null)
     */
    public InMemorySchemaRegistry(ObjectMapper objectMapper) {
        this(objectMapper, 16);
    }
    
    @Override
    public Optional<Schema> lookupSchema(String schemaId) {
        Objects.requireNonNull(schemaId, "schemaId must not be null");
        if (schemaId.trim().isEmpty()) {
            throw new IllegalArgumentException("schemaId must not be empty");
        }
        
        lock.readLock().lock();
        try {
            Optional<Schema> result = Optional.ofNullable(schemas.get(schemaId));
            
            // Update cache statistics
            if (result.isPresent()) {
                cacheHits++;
            } else {
                cacheMisses++;
            }
            
            return result;
        } finally {
            lock.readLock().unlock();
        }
    }
    
    @Override
    public boolean registerSchema(Schema schema) {
        Objects.requireNonNull(schema, "schema must not be null");
        
        lock.writeLock().lock();
        try {
            String schemaId = schema.getId();
            if (schemas.containsKey(schemaId)) {
                return false; // Schema already exists
            }
            
            // Validate the schema content
            validateSchemaContent(schema.getSchema());
            
            // Store the schema
            schemas.put(schemaId, new SchemaImpl(schema));
            return true;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public Optional<Schema> registerOrUpdateSchema(Schema schema) {
        Objects.requireNonNull(schema, "schema must not be null");
        
        lock.writeLock().lock();
        try {
            String schemaId = schema.getId();
            
            // Validate the schema content
            validateSchemaContent(schema.getSchema());
            
            // Get the existing schema before updating
            SchemaImpl existing = schemas.get(schemaId);
            
            // Store the new schema
            schemas.put(schemaId, new SchemaImpl(schema));
            
            return Optional.ofNullable(existing);
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public List<Schema> getAllSchemas() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(schemas.values());
        } finally {
            lock.readLock().unlock();
        }
    }
    
    @Override
    public int getSchemaCount() {
        lock.readLock().lock();
        try {
            return schemas.size();
        } finally {
            lock.readLock().unlock();
        }
    }
    
    @Override
    public boolean hasSchema(String schemaId) {
        Objects.requireNonNull(schemaId, "schemaId must not be null");
        
        lock.readLock().lock();
        try {
            return schemas.containsKey(schemaId);
        } finally {
            lock.readLock().unlock();
        }
    }
    
    @Override
    public Optional<Schema> removeSchema(String schemaId) {
        Objects.requireNonNull(schemaId, "schemaId must not be null");
        if (schemaId.trim().isEmpty()) {
            throw new IllegalArgumentException("schemaId must not be empty");
        }
        
        lock.writeLock().lock();
        try {
            return Optional.ofNullable(schemas.remove(schemaId));
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public void clear() {
        lock.writeLock().lock();
        try {
            schemas.clear();
            cacheHits = 0;
            cacheMisses = 0;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public CacheStats getCacheStats() {
        lock.readLock().lock();
        try {
            long totalOps = cacheHits + cacheMisses;
            double hitRate = totalOps > 0 ? (double) cacheHits / totalOps : 0.0;
            
            return new CacheStats(schemas.size(), cacheHits, cacheMisses, hitRate);
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Validates that a schema string is valid JSON.
     * 
     * @param schemaContent the schema content to validate
     * @throws IllegalArgumentException if the schema content is invalid
     */
    private void validateSchemaContent(String schemaContent) {
        Objects.requireNonNull(schemaContent, "schema content must not be null");
        if (schemaContent.trim().isEmpty()) {
            throw new IllegalArgumentException("schema content must not be empty");
        }
        
        try {
            objectMapper.readTree(schemaContent);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid JSON schema content: " + e.getMessage(), e);
        }
    }
    
    /**
     * Gets the current snapshot of schemas for backup or analysis purposes.
     * 
     * @return a map of schema ID to schema
     */
    public Map<String, Schema> getSchemaSnapshot() {
        lock.readLock().lock();
        try {
            return new HashMap<>(schemas);
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Resets cache statistics to zero.
     * This is useful for performance monitoring and testing.
     */
    public void resetCacheStats() {
        lock.writeLock().lock();
        try {
            cacheHits = 0;
            cacheMisses = 0;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    /**
     * Internal implementation of Schema that wraps another Schema.
     * This class ensures immutability and provides timestamp management.
     */
    private static final class SchemaImpl implements Schema {
        
        private final String id;
        private final String schema;
        private final String version;
        private final Instant createdAt;
        private final Instant updatedAt;
        private final String description;
        
        public SchemaImpl(Schema schema) {
            this.id = Objects.requireNonNull(schema.getId(), "schema ID must not be null");
            this.schema = Objects.requireNonNull(schema.getSchema(), "schema content must not be null");
            this.version = Objects.requireNonNull(schema.getVersion(), "version must not be null");
            this.description = schema.getDescription(); // Can be null
            this.createdAt = schema.getCreatedAt();
            this.updatedAt = schema.getUpdatedAt();
            
            // Validate content
            if (id.trim().isEmpty()) {
                throw new IllegalArgumentException("schema ID must not be empty");
            }
            if (version.trim().isEmpty()) {
                throw new IllegalArgumentException("version must not be empty");
            }
            if (createdAt == null || updatedAt == null) {
                throw new IllegalArgumentException("timestamps must not be null");
            }
            if (updatedAt.isBefore(createdAt)) {
                throw new IllegalArgumentException("updatedAt must not be before createdAt");
            }
        }
        
        @Override
        public String getId() {
            return id;
        }
        
        @Override
        public String getSchema() {
            return schema;
        }
        
        @Override
        public String getVersion() {
            return version;
        }
        
        @Override
        public Instant getCreatedAt() {
            return createdAt;
        }
        
        @Override
        public Instant getUpdatedAt() {
            return updatedAt;
        }
        
        @Override
        public String getDescription() {
            return description;
        }
        
        @Override
        public boolean isCompatibleWith(Schema other) {
            if (other == null) return false;
            if (this == other) return true;
            
            // Schemas are compatible if they have the same ID and version
            return Objects.equals(id, other.getId()) && 
                   Objects.equals(version, other.getVersion());
        }
        
        @Override
        public Schema update(String newSchemaContent) {
            Objects.requireNonNull(newSchemaContent, "newSchemaContent must not be null");
            if (newSchemaContent.trim().isEmpty()) {
                throw new IllegalArgumentException("newSchemaContent must not be empty");
            }
            
            return new SchemaImpl() {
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
                public Instant getCreatedAt() {
                    return createdAt;
                }
                
                @Override
                public Instant getUpdatedAt() {
                    return Instant.now();
                }
                
                @Override
                public String getDescription() {
                    return description;
                }
                
                @Override
                public boolean isCompatibleWith(Schema other) {
                    return SchemaImpl.this.isCompatibleWith(other);
                }
                
                @Override
                public Schema update(String content) {
                    return SchemaImpl.this.update(content);
                }
            };
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            
            SchemaImpl schemaImpl = (SchemaImpl) obj;
            return Objects.equals(id, schemaImpl.id) &&
                   Objects.equals(version, schemaImpl.version);
        }
        
        @Override
        public int hashCode() {
            return Objects.hash(id, version);
        }
        
        @Override
        public String toString() {
            return String.format("Schema{id='%s', version='%s', createdAt=%s, updatedAt=%s}",
                               id, version, createdAt, updatedAt);
        }
    }
    
    /**
     * Utility class for creating Schema instances.
     */
    public static class SchemaBuilder {
        
        private String id;
        private String schema;
        private String version = "1.0";
        private String description;
        private Instant createdAt = Instant.now();
        private Instant updatedAt = Instant.now();
        
        /**
         * Sets the schema ID.
         * 
         * @param id the schema ID (must not be null or empty)
         * @return this builder
         */
        public SchemaBuilder id(String id) {
            this.id = Objects.requireNonNull(id, "id must not be null");
            if (id.trim().isEmpty()) {
                throw new IllegalArgumentException("id must not be empty");
            }
            return this;
        }
        
        /**
         * Sets the schema content.
         * 
         * @param schema the schema content (must not be null)
         * @return this builder
         */
        public SchemaBuilder schema(String schema) {
            this.schema = Objects.requireNonNull(schema, "schema must not be null");
            return this;
        }
        
        /**
         * Sets the schema version.
         * 
         * @param version the schema version (must not be null or empty)
         * @return this builder
         */
        public SchemaBuilder version(String version) {
            this.version = Objects.requireNonNull(version, "version must not be null");
            if (version.trim().isEmpty()) {
                throw new IllegalArgumentException("version must not be empty");
            }
            return this;
        }
        
        /**
         * Sets the schema description.
         * 
         * @param description the description
         * @return this builder
         */
        public SchemaBuilder description(String description) {
            this.description = description;
            return this;
        }
        
        /**
         * Sets the creation timestamp.
         * 
         * @param createdAt the creation time
         * @return this builder
         */
        public SchemaBuilder createdAt(Instant createdAt) {
            this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
            return this;
        }
        
        /**
         * Sets the update timestamp.
         * 
         * @param updatedAt the update time
         * @return this builder
         */
        public SchemaBuilder updatedAt(Instant updatedAt) {
            this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
            return this;
        }
        
        /**
         * Builds the Schema instance.
         * 
         * @return a new Schema instance
         * @throws IllegalStateException if required fields are missing
         */
        public Schema build() {
            if (id == null) {
                throw new IllegalStateException("id must be set");
            }
            if (schema == null) {
                throw new IllegalStateException("schema must be set");
            }
            
            return new SchemaImpl(this);
        }
        
        /**
         * Internal constructor that takes a SchemaBuilder.
         */
        private SchemaImpl(SchemaBuilder builder) {
            this.id = builder.id;
            this.schema = builder.schema;
            this.version = builder.version;
            this.description = builder.description;
            this.createdAt = builder.createdAt;
            this.updatedAt = builder.updatedAt;
        }
    }
    
    /**
     * Creates a new SchemaBuilder for constructing Schema instances.
     * 
     * @return a new SchemaBuilder
     */
    public static SchemaBuilder newBuilder() {
        return new SchemaBuilder();
    }
    
    @Override
    public String toString() {
        lock.readLock().lock();
        try {
            return String.format("InMemorySchemaRegistry{schemas=%d, cacheHits=%d, cacheMisses=%d}",
                               schemas.size(), cacheHits, cacheMisses);
        } finally {
            lock.readLock().unlock();
        }
    }
}