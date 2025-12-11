# Workflow Engine Core Domain Model

This repository contains the core domain model classes for a workflow engine implementation. The classes provide a comprehensive foundation for managing workflow executions, document processing, and schema validation.

## Overview

The implementation includes six main components:

1. **ExecutionContext** - Maintains the state of workflow execution
2. **DocumentContext** - Thread-safe JSON document wrapper with schema validation
3. **NodeExecution** - Record representing individual node execution details
4. **ExecutionResult** - Final result of workflow execution
5. **WorkflowMetadata** - Static metadata about workflow definitions
6. **SchemaRegistry** - Thread-safe schema management with caching

## Architecture

### Core Classes

#### ExecutionContext
- **Purpose**: Context object that maintains workflow execution state
- **Features**:
  - Thread-safe state management using atomic references
  - Controlled mutations through dedicated methods
  - Immutable core data with controlled updates
  - Comprehensive execution tracking and timing

#### DocumentContext
- **Purpose**: Thread-safe JSON document wrapper with snapshot/rollback
- **Features**:
  - JsonPath-based document navigation
  - Schema validation support
  - Stack-based snapshot mechanism
  - ReentrantReadWriteLock for thread safety
  - Automatic validation on mutations

#### NodeExecution (Record)
- **Purpose**: Immutable record of individual node execution
- **Features**:
  - Success/failure tracking
  - Timing and duration calculation
  - Error message handling
  - Enricher name association
  - Static factory methods for common scenarios

#### ExecutionResult
- **Purpose**: Final result representation of workflow execution
- **Features**:
  - JSON serialization/deserialization
  - Execution trace analysis
  - Statistical calculations (success/failure counts, timing)
  - Detailed reporting capabilities
  - Immutable design

#### WorkflowMetadata
- **Purpose**: Static metadata for workflow definitions
- **Features**:
  - Workflow identity and versioning
  - Structure information (start/terminal nodes)
  - Timestamp tracking
  - Immutable design

#### SchemaRegistry Interface & Implementation
- **Purpose**: Thread-safe schema management with caching
- **Features**:
  - Schema lookup and registration
  - Cache statistics tracking
  - Concurrent access support
  - Builder pattern for schema creation

## Key Design Principles

### Thread Safety
- All classes use appropriate concurrency mechanisms:
  - `ReentrantReadWriteLock` for document operations
  - `ConcurrentHashMap` for registry storage
  - `AtomicReference` for status management
  - `CopyOnWriteArrayList` for execution tracking

### Immutability
- Core data is immutable after construction
- Controlled mutation through specific methods
- Defensive copying for collections
- Validation at construction time

### Validation
- Comprehensive input validation
- Null checks throughout
- Business rule validation
- Schema validation integration points

### Error Handling
- Descriptive exception messages
- IllegalArgumentException for validation failures
- Optional return types for graceful error handling
- RuntimeException for serialization issues

## Usage Examples

### Creating an ExecutionContext

```java
ObjectMapper mapper = new ObjectMapper();
JsonNode document = mapper.createObjectNode().put("name", "John Doe");
DocumentContext docContext = new DocumentContext(document, mapper);

ExecutionContext context = ExecutionContext.create(
    "workflow-001", 
    "exec-123", 
    docContext, 
    "start-node"
);
```

### Adding Node Executions

```java
NodeExecution execution = NodeExecution.success(
    "node-001", 
    "data-enricher", 
    Instant.now(), 
    Instant.now().plusSeconds(10), 
    "node-002"
);

context.addNodeExecution(execution);
context.complete();
```

### Working with DocumentContext

```java
DocumentContext docContext = new DocumentContext(document, schema, mapper);
JsonPointer pointer = JsonPointer.compile("/name");

// Get value
JsonNode value = docContext.getValue(pointer);

// Create snapshot and mutate
docContext.snapshot();
docContext.mutate(pointer, mapper.createObjectNode().put("name", "Jane Doe"));

// Rollback if needed
docContext.rollback();
```

### Schema Registry

```java
SchemaRegistry registry = new InMemorySchemaRegistry(mapper);

Schema schema = InMemorySchemaRegistry.newBuilder()
    .id("user-schema")
    .version("1.0")
    .description("User document schema")
    .schema("{\"type\": \"object\"}")
    .build();

registry.registerSchema(schema);
Optional<Schema> found = registry.lookupSchema("user-schema");
```

## Testing

The implementation includes comprehensive unit tests covering:

- Constructor validation
- Thread safety operations
- Edge cases and error conditions
- Serialization/deserialization
- Concurrent access patterns
- Performance characteristics

## Dependencies

- **Jackson** (2.15.2) - JSON processing
- **JSON Schema Validator** (4.1.9) - Schema validation
- **JUnit 5** (5.10.0) - Testing framework
- **Mockito** (5.3.1) - Mocking for tests

## Build & Development

### Prerequisites
- Java 17 or higher
- Maven 3.6+

### Build Commands
```bash
# Compile
mvn clean compile

# Run tests
mvn test

# Generate JAR
mvn package

# Generate Javadoc
mvn javadoc:javadoc
```

## Future Enhancements

1. **Schema Validation**: Integration with actual JSON schema validation library
2. **Persistence**: Database storage for execution contexts and results
3. **Monitoring**: Metrics and monitoring integration
4. **Distributed Execution**: Support for distributed workflow execution
5. **Performance Optimization**: Query optimization and caching strategies

## License

This implementation is provided as-is for workflow engine development.