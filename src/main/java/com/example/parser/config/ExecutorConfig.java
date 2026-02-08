package com.example.parser.config;

// заметка сделать аккуратнее
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ExecutorConfig {

    @Bean
    public ThreadPoolExecutor parserExecutor() {
        return new ThreadPoolExecutor(
                8,
                8,
                60L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(200),
                new ParserThreadFactory(),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    private static final class ParserThreadFactory implements ThreadFactory {
        private final AtomicInteger counter = new AtomicInteger(1);

        @Override
        public Thread newThread(Runnable runnable) {
            return new Thread(runnable, "parser-" + counter.getAndIncrement());
        }
    }
}
