package com.Jobplatform.DistributedJobPlatform.executor;

public interface JobExecutor {

    /**
     * Returns the JobType string this executor handles.
     * Used by ExecutorRegistry to route jobs to the right executor.
     */
    String getSupportedType();

    /**
     * Executes the job. Takes the raw JSON payload string,
     * returns a JobExecutionResult containing output data.
     * Throws JobExecutionException on failure - this signals
     * the worker to trigger the retry mechanism.
     */
    JobExecutionResult execute(String payload) throws JobExecutionException;
}