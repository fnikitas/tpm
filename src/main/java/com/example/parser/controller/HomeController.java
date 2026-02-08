package com.example.parser.controller;


import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    @GetMapping("/")
    public Map<String, Object> index() {
        return Map.of(
                "сервис", "Агрегатор Парсинга Цен",
                "статус", "Работает",
                "эндпоинты", Map.of(
                        "создатьЗадачу", "POST /tasks",
                        "статусЗадачи", "GET /tasks/{jobId}",
                        "разовыйПарсинг", "POST /parse",
                        "результаты", "GET /answer",
                        "тестовыеСтраницы", "GET /test-pages/{id}"
                )
        );
    }
}
