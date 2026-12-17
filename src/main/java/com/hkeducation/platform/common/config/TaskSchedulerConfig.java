package com.hkeducation.platform.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 自定義執行緒池配置。
 *
 * <p>遵循阿里巴巴 Java 開發手冊：禁止使用 Executors 建立執行緒池，
 * 必須顯式指定核心／最大執行緒數、有界佇列與拒絕策略，並為執行緒命名以便排查。</p>
 *
 * @author hk-education-platform team
 */
@Configuration
public class TaskSchedulerConfig {

    /** 定時任務排程執行緒數。 */
    private static final int SCHEDULER_POOL_SIZE = 4;

    /** 數據同步執行緒池核心執行緒數。 */
    private static final int SYNC_CORE_POOL_SIZE = 2;

    /** 數據同步執行緒池最大執行緒數。 */
    private static final int SYNC_MAX_POOL_SIZE = 4;

    /** 數據同步任務佇列容量（有界，防止記憶體溢出）。 */
    private static final int SYNC_QUEUE_CAPACITY = 32;

    /** 執行緒空閒存活秒數。 */
    private static final long KEEP_ALIVE_SECONDS = 60L;

    /** 關閉時等待任務完成秒數。 */
    private static final int AWAIT_TERMINATION_SECONDS = 30;

    /**
     * 定時任務排程器（@Scheduled 使用）。
     *
     * @return 排程器
     */
    @Bean
    public ThreadPoolTaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(SCHEDULER_POOL_SIZE);
        scheduler.setThreadNamePrefix("hk-edu-scheduler-");
        scheduler.setWaitForTasksToCompleteOnShutdown(true);
        scheduler.setAwaitTerminationSeconds(AWAIT_TERMINATION_SECONDS);
        return scheduler;
    }

    /**
     * 公開數據同步專用執行緒池。
     *
     * @return 執行緒池
     */
    @Bean(name = "dataSyncExecutor")
    public ThreadPoolExecutor dataSyncExecutor() {
        return new ThreadPoolExecutor(
                SYNC_CORE_POOL_SIZE,
                SYNC_MAX_POOL_SIZE,
                KEEP_ALIVE_SECONDS,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(SYNC_QUEUE_CAPACITY),
                new NamedThreadFactory("hk-edu-data-sync-"),
                new ThreadPoolExecutor.CallerRunsPolicy());
    }

    /**
     * 具名執行緒工廠，便於日誌與堆疊排查。
     */
    private static final class NamedThreadFactory implements ThreadFactory {

        /** 執行緒名稱前綴。 */
        private final String prefix;

        /** 執行緒序號。 */
        private final AtomicInteger sequence = new AtomicInteger(1);

        private NamedThreadFactory(String prefix) {
            this.prefix = prefix;
        }

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, prefix + sequence.getAndIncrement());
            thread.setDaemon(false);
            return thread;
        }
    }
}
