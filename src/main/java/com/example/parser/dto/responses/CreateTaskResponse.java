package com.example.parser.dto.responses;

// Ответ API с идентификатором созданной задачи.
import java.util.UUID;

public record CreateTaskResponse(UUID jobId) {
}
