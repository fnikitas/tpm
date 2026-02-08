package com.example.parser.service;

// Основной сервис запуска задач, подсчета прогресса и сохранения снапшотов.
import com.example.parser.dto.responses.AnswerItemResponse;
import com.example.parser.dto.responses.TaskProgressResponse;
import com.example.parser.model.ParseJob;
import com.example.parser.model.ProductSnapshot;
import com.example.parser.model.ProductSource;
import com.example.parser.model.enums.ParseJobStatus;
import com.example.parser.model.enums.SnapshotStatus;
import com.example.parser.repo.ParseJobRepository;
import com.example.parser.repo.ProductSnapshotRepository;
import com.example.parser.repo.ProductSourceRepository;
import com.example.parser.util.ParsedProductData;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class JobService {

    private static final Logger log = LoggerFactory.getLogger(JobService.class);

    private final ParseJobRepository parseJobRepository;
    private final ProductSourceRepository productSourceRepository;
    private final ProductSnapshotRepository productSnapshotRepository;
    private final ParsingService parsingService;
    private final ThreadPoolExecutor parserExecutor;
    private final SnapshotMapper snapshotMapper;

    private final ConcurrentHashMap<UUID, JobProgress> progressMap = new ConcurrentHashMap<>();

    public JobService(ParseJobRepository parseJobRepository,
                      ProductSourceRepository productSourceRepository,
                      ProductSnapshotRepository productSnapshotRepository,
                      ParsingService parsingService,
                      ThreadPoolExecutor parserExecutor,
                      SnapshotMapper snapshotMapper) {
        this.parseJobRepository = parseJobRepository;
        this.productSourceRepository = productSourceRepository;
        this.productSnapshotRepository = productSnapshotRepository;
        this.parsingService = parsingService;
        this.parserExecutor = parserExecutor;
        this.snapshotMapper = snapshotMapper;
    }

    public UUID createTask(List<String> urls, boolean force) {
        List<String> cleanUrls = urls.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .distinct()
                .toList();

        if (cleanUrls.isEmpty()) {
            throw new IllegalArgumentException("Не передан ни один корректный URL");
        }

        ParseJob job = new ParseJob();
        job.setId(UUID.randomUUID());
        job.setCreatedAt(LocalDateTime.now());
        job.setStatus(ParseJobStatus.RUNNING);
        job.setTotalUrls(cleanUrls.size());
        job.setSuccessCount(0);
        job.setFailCount(0);
        parseJobRepository.save(job);

        JobProgress progress = new JobProgress(cleanUrls.size());
        progressMap.put(job.getId(), progress);

        parserExecutor.execute(() -> processJob(job.getId(), cleanUrls, force, progress));
        return job.getId();
    }

    public TaskProgressResponse getProgress(UUID jobId) {
        JobProgress inMemory = progressMap.get(jobId);
        if (inMemory != null) {
            return new TaskProgressResponse(
                    jobId,
                    inMemory.status,
                    inMemory.total,
                    inMemory.success.get(),
                    inMemory.fail.get()
            );
        }

        ParseJob job = parseJobRepository.findById(jobId)
                .orElseThrow(() -> new NoSuchElementException("Задача не найдена: " + jobId));

        return new TaskProgressResponse(
                job.getId(),
                job.getStatus(),
                job.getTotalUrls(),
                job.getSuccessCount(),
                job.getFailCount()
        );
    }

    public AnswerItemResponse parseSingle(String url) {
        return snapshotMapper.toResponse(parseAndStore(url, false));
    }

    public ProductSnapshot parseAndStore(String url, boolean force) {
        ProductSource source = resolveSource(url, force);
        LocalDateTime parsedAt = LocalDateTime.now();

        try {
            ParsedProductData parsed = parsingService.parseUrl(url);
            ProductSnapshot snapshot = new ProductSnapshot();
            snapshot.setSource(source);
            snapshot.setTitle(parsed.title());
            snapshot.setShortDescription(parsed.shortDescription());
            snapshot.setPrice(parsed.price());
            snapshot.setCurrency(parsed.currency());
            snapshot.setPublishDate(parsed.publishDate());
            snapshot.setParsedAt(parsedAt);
            snapshot.setStatus(SnapshotStatus.OK);
            snapshot.setError(null);
            return productSnapshotRepository.save(snapshot);
        } catch (Exception ex) {
            log.error("Ошибка парсинга URL {}", url, ex);
            ProductSnapshot failed = new ProductSnapshot();
            failed.setSource(source);
            failed.setTitle("Ошибка парсинга");
            failed.setShortDescription("Не удалось распарсить страницу товара");
            failed.setPrice(null);
            failed.setCurrency(null);
            failed.setPublishDate(null);
            failed.setParsedAt(parsedAt);
            failed.setStatus(SnapshotStatus.FAILED);
            failed.setError(truncate(ex.getMessage(), 3900));
            return productSnapshotRepository.save(failed);
        }
    }

    private void processJob(UUID jobId, List<String> urls, boolean force, JobProgress progress) {
        log.info("Задача {} запущена. URL: {}", jobId, urls.size());

        CountDownLatch latch = new CountDownLatch(urls.size());
        for (String url : urls) {
            parserExecutor.execute(() -> {
                try {
                    ProductSnapshot snapshot = parseAndStore(url, force);
                    if (snapshot.getStatus() == SnapshotStatus.OK) {
                        progress.success.incrementAndGet();
                    } else {
                        progress.fail.incrementAndGet();
                    }
                } catch (Exception ex) {
                    log.error("Непредвиденная ошибка при обработке URL {} в задаче {}", url, jobId, ex);
                    progress.fail.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        try {
            latch.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Задача {} была прервана во время ожидания завершения", jobId);
        } finally {
            progress.status = ParseJobStatus.COMPLETED;
            finalizeJob(jobId, progress);
            progressMap.remove(jobId);
            log.info("Задача {} завершена. Успешно={}, Ошибок={}", jobId, progress.success.get(), progress.fail.get());
        }
    }

    private void finalizeJob(UUID jobId, JobProgress progress) {
        ParseJob job = parseJobRepository.findById(jobId)
                .orElseThrow(() -> new NoSuchElementException("Задача не найдена при финализации: " + jobId));
        job.setStatus(ParseJobStatus.COMPLETED);
        job.setSuccessCount(progress.success.get());
        job.setFailCount(progress.fail.get());
        parseJobRepository.save(job);
    }

    private ProductSource resolveSource(String url, boolean force) {
        ProductSource source = productSourceRepository.findByUrl(url).orElse(null);
        if (source != null) {
            if (force && !source.isActive()) {
                source.setActive(true);
                return productSourceRepository.save(source);
            }
            return source;
        }

        ProductSource created = new ProductSource();
        created.setUrl(url);
        created.setActive(true);
        created.setCreatedAt(LocalDateTime.now());

        try {
            return productSourceRepository.save(created);
        } catch (DataIntegrityViolationException ex) {
            return productSourceRepository.findByUrl(url)
                    .orElseThrow(() -> new IllegalStateException("Не удалось определить источник для URL: " + url));
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private static final class JobProgress {
        private final int total;
        private final AtomicInteger success = new AtomicInteger(0);
        private final AtomicInteger fail = new AtomicInteger(0);
        private volatile ParseJobStatus status = ParseJobStatus.RUNNING;

        private JobProgress(int total) {
            this.total = total;
        }
    }
}
