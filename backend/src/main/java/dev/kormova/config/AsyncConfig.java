package dev.kormova.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;

/** Background work (indexing, alert matching, notifications) runs on virtual threads. */
@Configuration
public class AsyncConfig {
    @Bean(name = {"taskExecutor", "applicationTaskExecutor"})
    TaskExecutor taskExecutor() {
        var executor = new SimpleAsyncTaskExecutor("kormova-async-");
        executor.setVirtualThreads(true);
        return executor;
    }
}
