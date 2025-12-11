package com.workflowengine.core.schema;

import java.util.List;
import java.util.Optional;

/**
 * Interface for a thread-safe schema registry that manages JSON schemas.
 * 
 * This registry provides methods for registering, looking up, and managing schemas
 * with caching capabilities for optimal performance.
 * 
 * @since 1.0.0
 */
public interface SchemaRegistry {
    
    /**
     * Looks up a schema by its identifier.
     * 
     * @param schemaId the unique identifier of the schema (must not be null or empty)
     * @return an Optional containing the schema if found, empty otherwise
     * @throws IllegalArgumentException if schemaId is invalid
     */
    Optional<Schema> lookupSchema(String schemaId);
    
    /**
     * Registers a new schema in the registry.
     * 
     * @param schema the schema to register (must not be null)
     * @return true if the schema was registered, false if a schema with the same ID already exists
     * @throws IllegalArgumentException if the schema is invalid
     */
    boolean registerSchema(Schema schema);
    
    /**
     * Registers or updates a schema in the registry.
     * 
     * @param schema the schema to register or update (must not be null)
     * @return the previous schema with the same ID, if any
     */
    Optional<Schema> registerOrUpdateSchema(Schema schema);
    
    /**
     * Gets all registered schemas.
     * 
     * @return an immutable list of all registered schemas
     */
    List<Schema> getAllSchemas();
    
    /**
     * Gets the count of registered schemas.
     * 
     * @return the schema count
     */
    int getSchemaCount();
    
    /**
     * Checks if a schema with the specified ID exists.
     * 
     * @param schemaId the schema identifier (must not be null)
     * @return true if a schema exists, false otherwise
     */
    boolean hasSchema(String schemaId);
    
    /**
     * Removes a schema from the registry.
     * 
     * @param schemaId the identifier of the schema to remove (must not be null or empty)
     * @return the removed schema if found, empty otherwise
     */
    Optional<Schema> removeSchema(String schemaId);
    
    /**
     * Clears all schemas from the registry.
     */
    void clear();
    
    /**
     * Gets cache statistics for monitoring purposes.
     * 
     * @return a CacheStats object containing cache information
     */
    CacheStats getCacheStats();
    
    /**
     * Interface representing a JSON Schema.
     * 
     * @since 1.0.0
     */
    interface Schema {
        
        /**
         * Gets the unique identifier of this schema.
         * 
         * @return the schema ID
         */
        String getId();
        
        /**
         * Gets the schema content as a JSON string.
         * 
         * @return the schema content
         */
        String getSchema();
        
        /**
         * Gets the version of this schema.
         * 
         * @return the schema version
         */
        String getVersion();
        
        /**
         * Gets the creation timestamp.
         * 
         * @return the creation time
         */
        java.time.Instant getCreatedAt();
        
        /**
         * Gets the last update timestamp.
         * 
         * @return the update time
         */
        java.time.Instant getUpdatedAt();
        
        /**
         * Gets the description of this schema.
         * 
         * @return the description
         */
        String getDescription();
        
        /**
         * Checks if this schema is equal to another schema.
         * 
         * @param other the other schema
         * @return true if both schemas have the same ID and content
         */
        boolean isCompatibleWith(Schema other);
        
        /**
         * Creates a copy of this schema with updated content.
         * 
         * @param newSchemaContent the new schema content (must not be null)
         * @return a new Schema instance with updated content
         */
        Schema update(String newSchemaContent);
    }
    
    /**
     * Record representing cache statistics for monitoring.
     * 
     * @param totalSchemas the total number of schemas in the registry
     * @param cacheHits the number of cache hits
     * @param cacheMisses the number of cache misses
     * @param hitRate the cache hit rate (0.0 to 1.0)
     */
    record CacheStats(
            int totalSchemas,
            long cacheHits,
            long cacheMisses,
            double hitRate
    ) {
        
        /**
         * Creates a CacheStats record.
         * 
         * @param totalSchemas the total number of schemas
         * @param cacheHits the number of cache hits
         * @param cacheMisses the number of cache misses
         * @param hitRate the cache hit rate
         * @throws IllegalArgumentException if parameters are invalid
         */
        public CacheStats {
            if (totalSchemas < 0) {
                throw new IllegalArgumentException("totalSchemas must not be negative");
            }
            if (cacheHits < 0) {
                throw new IllegalArgumentException("cacheHits must not be negative");
            }
            if (cacheMisses < 0) {
                throw new IllegalArgumentException("cacheMisses must not be negative");
            }
            if (hitRate < 0.0 || hitRate > 1.0) {
                throw new IllegalArgumentException("hitRate must be between 0.0 and 1.0");
            }
        }
        
        /**
         * Gets the total number of cache operations.
         * 
         * @return the total operations
         */
        public long getTotalOperations() {
            return cacheHits + cacheMisses;
        }
        
        /**
         * Gets the cache miss rate.
         * 
         * @return the miss rate
         */
        public double getMissRate() {
            long total = getTotalOperations();
            return total > 0 ? (double) cacheMisses / total : 0.0;
        }
        
        /**
         * Creates a string representation of the cache statistics.
         * 
         * @return a formatted string
         */
        public String toString() {
            return String.format("CacheStats{totalSchemas=%d, hits=%d, misses=%d, hitRate=%.2f%%, missRate=%.2f%%}",
                               totalSchemas, cacheHits, cacheMisses, hitRate * 100, getMissRate() * 100);
        }
    }
}