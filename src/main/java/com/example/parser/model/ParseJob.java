package com.example.parser.model;

// Сущность пакетной задачи парсинга с итоговой статистикой.
import com.example.parser.model.enums.ParseJobStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "parse_jobs")
public class ParseJob {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ParseJobStatus status;

    @Column(nullable = false)
    private int totalUrls;

    @Column(nullable = false)
    private int successCount;

    @Column(nullable = false)
    private int failCount;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public ParseJobStatus getStatus() {
        return status;
    }

    public void setStatus(ParseJobStatus status) {
        this.status = status;
    }

    public int getTotalUrls() {
        return totalUrls;
    }

    public void setTotalUrls(int totalUrls) {
        this.totalUrls = totalUrls;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public int getFailCount() {
        return failCount;
    }

    public void setFailCount(int failCount) {
        this.failCount = failCount;
    }
}
