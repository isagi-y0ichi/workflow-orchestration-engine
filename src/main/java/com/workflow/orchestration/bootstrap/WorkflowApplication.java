package com.workflow.orchestration.bootstrap;

import io.dropwizard.Application;
import io.dropwizard.setup.Bootstrap;
import io.dropwizard.setup.Environment;

public class WorkflowApplication extends Application<WorkflowConfiguration> {

    public static void main(final String[] args) throws Exception {
        new WorkflowApplication().run(args);
    }

    @Override
    public String getName() {
        return "Workflow Orchestration Engine";
    }

    @Override
    public void initialize(final Bootstrap<WorkflowConfiguration> bootstrap) {
        // Application initialization
    }

    @Override
    public void run(final WorkflowConfiguration configuration,
                    final Environment environment) {
        // Register resources, health checks, etc.
    }

}
