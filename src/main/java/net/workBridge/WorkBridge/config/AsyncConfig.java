package net.workBridge.WorkBridge.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/*
 * Backs @Async methods used for notification sends (SMS/email)
 * that shouldn't make the caller wait — e.g. notifying nearby
 * workers about a new service request. Without this, Spring's
 * default @Async behavior spawns a brand new, uncapped thread per
 * call, which is its own risk under load; a bounded pool with a
 * queue is the safer version of "don't block the caller."
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "notificationExecutor")
    public Executor notificationExecutor() {

        ThreadPoolTaskExecutor executor =
                new ThreadPoolTaskExecutor();

        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(16);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("wb-notify-");

        executor.initialize();

        return executor;
    }
}
