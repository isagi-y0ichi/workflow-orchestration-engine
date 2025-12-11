# Workflow Orchestration Engine

A robust, scalable workflow orchestration engine built with Dropwizard, designed to execute complex business logic through defined schemas.

## Architecture Overview

The Workflow Orchestration Engine is built as a modular system where workflows are defined as schemas and executed by a core engine.

### Key Components

*   **Engine Core (`com.workflow.orchestration.engine`)**: The central execution unit that parses workflow definitions and manages the state transition of a workflow instance.
*   **Schema Management (`com.workflow.orchestration.schema`)**: Responsible for validating and loading workflow definitions (JSON/YAML).
*   **Enricher Framework (`com.workflow.orchestration.enricher`)**: A plugin-based system to fetch external data (enrichment) required for workflow decisions.
*   **Condition Framework (`com.workflow.orchestration.condition`)**: Evaluates logic gates and transition conditions to determine the next step in the workflow.
*   **Transformation DSL (`com.workflow.orchestration.transform`)**: Handles data transformation between workflow steps using a domain-specific language or standard mapping tools (like JSONPath).
*   **Resilience Patterns (`com.workflow.orchestration.resilience`)**: Implements retry logic, circuit breakers, and fallbacks for external interactions.
*   **Storage (Aerospike)**: High-performance NoSQL storage for workflow definitions and execution state.
*   **REST API (`com.workflow.orchestration.http`)**: Exposes endpoints for triggering workflows, checking status, and managing definitions.

## Key Design Principles

1.  **Schema-Driven**: Logic is defined in data (schemas), not code. This allows for dynamic updates to business logic without redeploying the application.
2.  **Stateless Execution**: The engine is designed to be stateless where possible, persisting execution context to external storage (Aerospike) to support horizontal scaling.
3.  **Extensibility**: Enrichers, conditions, and transformers are designed as interfaces that can be easily extended with new implementations.
4.  **Resilience**: Built-in fault tolerance using circuit breakers and retries for all external dependencies.
5.  **Observability**: Comprehensive logging (SLF4J/Logback) and metrics integration.

## Quick Start Guide

### Prerequisites

*   Java 11 or higher
*   Maven 3.6+
*   Aerospike (local instance or Docker container)

### Build Instructions

To build the project and generate the shaded JAR (fat JAR):

```bash
mvn clean package
```

This will produce `target/workflow-orchestration-engine-1.0.0-SNAPSHOT.jar`.

### Run Instructions

Start the application using the configuration file:

```bash
java -jar target/workflow-orchestration-engine-1.0.0-SNAPSHOT.jar server config.yml
```

*(Note: Ensure you have a `config.yml` created based on Dropwizard configuration)*

## Example Workflow Definition

Workflows are defined in JSON format. Below is a simple example of a workflow that validates a user and checks their credit score.

```json
{
  "workflowId": "credit-check-v1",
  "steps": [
    {
      "id": "validate_user",
      "type": "enrichment",
      "enricher": "UserValidationEnricher",
      "onSuccess": "check_score",
      "onFailure": "fail_workflow"
    },
    {
      "id": "check_score",
      "type": "enrichment",
      "enricher": "CreditScoreEnricher",
      "args": {
        "minScore": 600
      },
      "transitions": [
        {
          "condition": "$.score >= 600",
          "nextStep": "approve_application"
        },
        {
          "condition": "default",
          "nextStep": "reject_application"
        }
      ]
    },
    {
      "id": "approve_application",
      "type": "action",
      "action": "Approve",
      "nextStep": "end"
    },
    {
      "id": "reject_application",
      "type": "action",
      "action": "Reject",
      "nextStep": "end"
    },
    {
      "id": "fail_workflow",
      "type": "terminal",
      "status": "FAILED"
    },
    {
      "id": "end",
      "type": "terminal",
      "status": "COMPLETED"
    }
  ]
}
```

## API Documentation Outline

The application exposes the following REST endpoints:

### Workflow Management

*   `POST /api/workflows`: Create or update a workflow definition.
*   `GET /api/workflows/{workflowId}`: Retrieve a workflow definition.

### Workflow Execution

*   `POST /api/execute/{workflowId}`: Trigger a new execution of a workflow.
    *   **Body**: Initial payload/context variables.
*   `GET /api/execute/{executionId}`: Get the status and result of a workflow execution.

### Health Checks

*   `GET /healthcheck`: Application health status (Dropwizard standard).
*   `GET /metrics`: Application metrics.

