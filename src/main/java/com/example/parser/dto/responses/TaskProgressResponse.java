package com.example.parser.dto.responses;

// Ответ API со статусом и счетчиками выполнения задачи.
import com.example.parser.model.enums.ParseJobStatus;
import java.util.UUID;

public record TaskProgressResponse(
        UUID jobId,
        ParseJobStatus status,
        int total,
        int success,
        int fail
) {
}
