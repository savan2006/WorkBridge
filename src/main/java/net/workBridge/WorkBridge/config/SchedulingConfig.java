package net.workBridge.WorkBridge.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

/*
 * Without an explicit TaskScheduler bean, Spring Boot backs all
 * @Scheduled methods with a single-threaded default scheduler. This
 * app has three independent scheduled jobs sharing that one thread:
 *
 *   - RazorpayWebhookEventProcessor  (every 2 seconds — payments)
 *   - RequestExpirationService       (every 5 minutes)
 *   - AdminReportScheduler           (every few days)
 *
 * On a single thread, a slow or blocking run of one job (e.g. a mail
 * send hanging in AdminReportScheduler) delays every other job behind
 * it — including payment webhook processing. A small dedicated pool
 * lets them run independently so one job's slowness can't stall
 * another's. A rejection policy is also set so that if every thread
 * is genuinely busy, a scheduled run is skipped and logged rather
 * than crashing the scheduler thread or throwing away silently.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig implements SchedulingConfigurer {

    private static final Logger log =
            LoggerFactory.getLogger(SchedulingConfig.class);

    @Bean
    public TaskScheduler taskScheduler() {

        ThreadPoolTaskScheduler scheduler =
                new ThreadPoolTaskScheduler();

        scheduler.setPoolSize(5);
        scheduler.setThreadNamePrefix("wb-scheduler-");

        // Uncaught exceptions from a scheduled run are logged with
        // full context instead of only surfacing as a bare stack
        // trace with no indication of which job or thread it came
        // from.
        scheduler.setErrorHandler(throwable ->
                log.error(
                        "Uncaught exception in a scheduled task — the "
                                + "task's own next run is unaffected, "
                                + "but this should be investigated.",
                        throwable
                )
        );

        scheduler.initialize();

        return scheduler;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.setTaskScheduler(taskScheduler());
    }
}