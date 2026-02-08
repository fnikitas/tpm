package com.example.parser.service;

// Планировщик периодического перепарсинга активных источников.
import com.example.parser.model.ProductSource;
import com.example.parser.repo.ProductSourceRepository;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadPoolExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ReparseSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(ReparseSchedulerService.class);

    private final ProductSourceRepository productSourceRepository;
    private final JobService jobService;
    private final ThreadPoolExecutor parserExecutor;

    public ReparseSchedulerService(ProductSourceRepository productSourceRepository,
                                   JobService jobService,
                                   ThreadPoolExecutor parserExecutor) {
        this.productSourceRepository = productSourceRepository;
        this.jobService = jobService;
        this.parserExecutor = parserExecutor;
    }

    @Scheduled(fixedDelayString = "PT1M")
    public void reparseActiveSources() {
        List<ProductSource> activeSources = productSourceRepository.findByActiveTrue();
        if (activeSources.isEmpty()) {
            log.info("Планировщик: активные источники не найдены");
            return;
        }

        log.info("Планировщик: старт перепарсинга, источников={}", activeSources.size());
        CountDownLatch latch = new CountDownLatch(activeSources.size());

        for (ProductSource source : activeSources) {
            parserExecutor.execute(() -> {
                try {
                    jobService.parseAndStore(source.getUrl(), false);
                } catch (Exception ex) {
                    log.error("Планировщик: ошибка парсинга {}", source.getUrl(), ex);
                } finally {
                    latch.countDown();
                }
            });
        }

        try {
            latch.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Планировщик был прерван при ожидании завершения задач");
        }
        log.info("Планировщик: перепарсинг завершен");
    }
}
