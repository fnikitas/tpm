package com.example.parser.controller;

import com.example.parser.dto.responses.AnswerItemResponse;
import com.example.parser.model.enums.SnapshotStatus;
import com.example.parser.service.AnswerService;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AnswerController {

    private final AnswerService answerService;

    public AnswerController(AnswerService answerService) {
        this.answerService = answerService;
    }

    @GetMapping("/answer")
    public Page<AnswerItemResponse> getAnswers(
            @PageableDefault(sort = "parsedAt", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestParam(required = false) SnapshotStatus status,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String sourceContains,
            @RequestParam(defaultValue = "db") String mode
    ) {
        return answerService.findAnswers(pageable, status, minPrice, maxPrice, sourceContains, mode);
    }
}
