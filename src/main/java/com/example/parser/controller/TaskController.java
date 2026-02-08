package com.example.parser.controller;

// Контроллер для создания задач парсинга и получения их прогресса.
import com.example.parser.dto.requests.CreateTaskRequest;
import com.example.parser.dto.requests.ParseRequest;
import com.example.parser.dto.responses.AnswerItemResponse;
import com.example.parser.dto.responses.CreateTaskResponse;
import com.example.parser.dto.responses.TaskProgressResponse;
import com.example.parser.service.JobService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
public class TaskController {

    private final JobService jobService;

    public TaskController(JobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping("/tasks")
    public ResponseEntity<CreateTaskResponse> createTask(@Valid @RequestBody CreateTaskRequest request) {
        UUID jobId = jobService.createTask(request.getUrls(), request.isForce());
        return ResponseEntity.accepted().body(new CreateTaskResponse(jobId));
    }

    @GetMapping("/tasks/{jobId}")
    public TaskProgressResponse getTaskProgress(@PathVariable UUID jobId) {
        return jobService.getProgress(jobId);
    }

    @PostMapping("/parse")
    public AnswerItemResponse parseOnce(@Valid @RequestBody ParseRequest request) {
        return jobService.parseSingle(request.getUrl());
    }
}
