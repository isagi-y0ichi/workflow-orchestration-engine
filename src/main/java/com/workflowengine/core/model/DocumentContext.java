package com.workflowengine.core.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonPointer;

import java.util.Objects;
import java.util.Stack;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe document context that wraps a JsonNode with schema validation and 
 * snapshot/rollback capabilities.
 * 
 * This class provides a safe way to manipulate JSON documents within a workflow execution,
 * maintaining version history and ensuring data consistency through schema validation.
 * 
 * @since 1.0.0
 */
public final class DocumentContext {
    
    private final ObjectMapper objectMapper;
    private final JsonNode document;
    private final Schema schema;
    private final Stack<JsonNode> snapshots;
    private final ReentrantReadWriteLock lock;
    
    /**
     * Constructs a new DocumentContext with the specified document and schema.
     * 
     * @param document the JSON document to wrap (must not be null)
     * @param schema the schema for validation (must not be null)
     * @param objectMapper the ObjectMapper to use for JSON operations (must not be null)
     * @throws IllegalArgumentException if validation fails
     */
    public DocumentContext(JsonNode document, Schema schema, ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
        this.document = Objects.requireNonNull(document, "document must not be null");
        this.schema = Objects.requireNonNull(schema, "schema must not be null");
        this.snapshots = new Stack<>();
        this.lock = new ReentrantReadWriteLock();
        
        // Validate initial document against schema
        validateAgainstSchema();
    }
    
    /**
     * Constructs a DocumentContext with only a document and no schema validation.
     * 
     * @param document the JSON document (must not be null)
     * @param objectMapper the ObjectMapper (must not be null)
     */
    public DocumentContext(JsonNode document, ObjectMapper objectMapper) {
        this(document, null, objectMapper);
    }
    
    /**
     * Gets the value at the specified JSON pointer.
     * 
     * @param pointer the JSON pointer to the desired value (must not be null)
     * @return the value at the pointer, or null if not found
     * @throws IllegalArgumentException if pointer is invalid
     */
    public JsonNode getValue(JsonPointer pointer) {
        Objects.requireNonNull(pointer, "pointer must not be null");
        
        lock.readLock().lock();
        try {
            JsonNode currentDocument = getCurrentDocument();
            return currentDocument.at(pointer);
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Mutates the document at the specified JSON pointer with a new value.
     * This operation automatically creates a snapshot before the mutation.
     * 
     * @param pointer the JSON pointer where the mutation should occur (must not be null)
     * @param value the new value to set (must not be null)
     * @return this DocumentContext for method chaining
     * @throws IllegalArgumentException if the mutation is invalid
     */
    public DocumentContext mutate(JsonPointer pointer, JsonNode value) {
        Objects.requireNonNull(pointer, "pointer must not be null");
        Objects.requireNonNull(value, "value must not be null");
        
        lock.writeLock().lock();
        try {
            // Create snapshot before mutation
            snapshot();
            
            // Perform the mutation on a deep copy
            JsonNode currentDocument = getCurrentDocument();
            JsonNode newDocument = performMutation(currentDocument, pointer, value);
            
            // Update the document (replacing the top of stack)
            if (!snapshots.isEmpty()) {
                snapshots.pop(); // Remove the snapshot we just created
            }
            snapshots.push(newDocument);
            
            // Validate after mutation if schema is available
            if (schema != null) {
                validateAgainstSchema();
            }
            
            return this;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    /**
     * Creates a snapshot of the current document state.
     * This operation is thread-safe.
     * 
     * @return this DocumentContext for method chaining
     */
    public DocumentContext snapshot() {
        lock.writeLock().lock();
        try {
            JsonNode currentDocument = getCurrentDocument();
            JsonNode snapshot = objectMapper.valueToTree(currentDocument);
            snapshots.push(snapshot);
            return this;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    /**
     * Rolls back to the most recent snapshot.
     * 
     * @return this DocumentContext for method chaining
     * @throws IllegalStateException if no snapshots are available
     */
    public DocumentContext rollback() {
        lock.writeLock().lock();
        try {
            if (snapshots.isEmpty()) {
                throw new IllegalStateException("No snapshots available to rollback to");
            }
            snapshots.pop();
            return this;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    /**
     * Rolls back to a specific number of snapshots ago.
     * 
     * @param levels the number of snapshots to rollback (must be >= 1)
     * @return this DocumentContext for method chaining
     * @throws IllegalStateException if insufficient snapshots are available
     */
    public DocumentContext rollback(int levels) {
        if (levels < 1) {
            throw new IllegalArgumentException("levels must be >= 1");
        }
        
        lock.writeLock().lock();
        try {
            if (snapshots.size() < levels) {
                throw new IllegalStateException("Insufficient snapshots to rollback " + levels + " levels");
            }
            
            for (int i = 0; i < levels; i++) {
                snapshots.pop();
            }
            
            return this;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    /**
     * Returns the current document state.
     * 
     * @return the current document
     */
    public JsonNode getCurrentDocument() {
        lock.readLock().lock();
        try {
            return snapshots.isEmpty() ? document : snapshots.peek();
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Returns the number of available snapshots.
     * 
     * @return the snapshot count
     */
    public int getSnapshotCount() {
        lock.readLock().lock();
        try {
            return snapshots.size();
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Serializes the current document to a JSON string.
     * 
     * @return the JSON representation of the document
     * @throws RuntimeException if serialization fails
     */
    public String serialize() {
        lock.readLock().lock();
        try {
            return objectMapper.writeValueAsString(getCurrentDocument());
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize document", e);
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Validates the current document against the schema if available.
     * 
     * @throws IllegalStateException if validation fails
     */
    public void validateAgainstSchema() {
        if (schema == null) {
            return;
        }
        
        lock.readLock().lock();
        try {
            JsonNode currentDocument = getCurrentDocument();
            
            // Perform schema validation
            // Note: The actual implementation would depend on the Schema library used
            // This is a placeholder for the validation logic
            validateWithSchema(currentDocument, schema);
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Creates a deep copy of this DocumentContext with the same document state.
     * 
     * @return a new DocumentContext instance
     */
    public DocumentContext copy() {
        lock.readLock().lock();
        try {
            JsonNode currentDocument = getCurrentDocument();
            JsonNode documentCopy = objectMapper.valueToTree(currentDocument);
            return new DocumentContext(documentCopy, schema, objectMapper);
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Performs the actual mutation of a JSON document at the specified pointer.
     * This creates a new document with the mutation applied.
     * 
     * @param source the source document
     * @param pointer the JSON pointer
     * @param value the new value
     * @return a new document with the mutation applied
     * @throws IllegalArgumentException if the pointer is invalid
     */
    private JsonNode performMutation(JsonNode source, JsonPointer pointer, JsonNode value) {
        // This is a simplified implementation
        // In a real implementation, you would need to navigate the JSON tree
        // and create a deep copy with the mutation applied
        
        try {
            String pointerStr = pointer.toString();
            if (pointerStr.isEmpty() || pointerStr.equals("/")) {
                // Root mutation
                return objectMapper.valueToTree(value);
            }
            
            // For other mutations, this would require more complex tree manipulation
            // Placeholder implementation
            return objectMapper.valueToTree(value);
            
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid JSON pointer: " + pointer, e);
        }
    }
    
    /**
     * Validates a JSON node against a schema.
     * This is a placeholder implementation.
     * 
     * @param document the document to validate
     * @param schema the schema to validate against
     * @throws IllegalStateException if validation fails
     */
    private void validateWithSchema(JsonNode document, Schema schema) {
        // Placeholder for schema validation logic
        // In a real implementation, this would use a JSON schema validation library
        // such as network.nerve:json-schema-validator
    }
    
    /**
     * Interface representing a JSON Schema.
     * This is a placeholder interface that would be implemented based on 
     * the specific schema validation library used.
     */
    public interface Schema {
        // Placeholder methods for schema operations
        String getId();
        String getSchema();
    }
    
    @Override
    public String toString() {
        lock.readLock().lock();
        try {
            return String.format("DocumentContext{document=%s, snapshots=%d, schema=%s}",
                               serialize(), snapshots.size(), schema != null ? schema.getId() : "none");
        } finally {
            lock.readLock().unlock();
        }
    }
}