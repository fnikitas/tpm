package com.example.parser.dto.responses;

// DTO выдачи снапшота для эндпоинта /answer.
import com.example.parser.model.enums.SnapshotStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AnswerItemResponse(
        Long id,
        String sourceUrl,
        String title,
        String shortDescription,
        BigDecimal price,
        String currency,
        LocalDateTime publishDate,
        LocalDateTime parsedAt,
        SnapshotStatus status,
        String error
) {
}
