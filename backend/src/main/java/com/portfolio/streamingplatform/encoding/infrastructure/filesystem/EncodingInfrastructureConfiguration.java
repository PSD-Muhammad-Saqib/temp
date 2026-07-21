package com.portfolio.streamingplatform.encoding.infrastructure.filesystem;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

@Configuration
@EnableConfigurationProperties(EncodingProperties.class)
public class EncodingInfrastructureConfiguration {

    @Bean(name = "encodingTaskExecutor")
    public Executor encodingTaskExecutor(EncodingProperties properties) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("encoding-worker-");
        executor.setCorePoolSize(properties.getMaxParallelJobs());
        executor.setMaxPoolSize(properties.getMaxParallelJobs());
        executor.setQueueCapacity(properties.getQueueCapacity());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.initialize();
        return executor;
    }
}
