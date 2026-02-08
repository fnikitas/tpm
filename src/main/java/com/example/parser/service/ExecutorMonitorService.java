package com.example.parser.service;

// Мониторинг пула парсинга и аккуратное завершение потоков.
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ExecutorMonitorService {

    private static final Logger log = LoggerFactory.getLogger(ExecutorMonitorService.class);

    private final ThreadPoolExecutor parserExecutor;

    private volatile boolean running = true;
    private Thread monitorThread;

    public ExecutorMonitorService(ThreadPoolExecutor parserExecutor) {
        this.parserExecutor = parserExecutor;
    }

    @PostConstruct
    public void startMonitor() {
        monitorThread = new Thread(this::monitorLoop, "parser-pool-monitor");
        monitorThread.setDaemon(true);
        monitorThread.start();
    }

    @PreDestroy
    public void shutdown() {
        running = false;
        if (monitorThread != null) {
            monitorThread.interrupt();
        }

        parserExecutor.shutdown();
        try {
            if (!parserExecutor.awaitTermination(15, TimeUnit.SECONDS)) {
                parserExecutor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            parserExecutor.shutdownNow();
        }
    }

    private void monitorLoop() {
        while (running) {
            log.info(
                    "Пул парсера: размер={}, активные={}, в очереди={}",
                    parserExecutor.getPoolSize(),
                    parserExecutor.getActiveCount(),
                    parserExecutor.getQueue().size()
            );
            try {
                Thread.sleep(10_000L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                if (!running) {
                    break;
                }
            }
        }
    }
}
