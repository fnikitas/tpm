package com.example.parser.controller;


import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestPagesController {

    private final ResourceLoader resourceLoader;

    public TestPagesController(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    @GetMapping(value = "/test-pages/{id}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> getTestPage(@PathVariable int id) throws IOException {
        Resource resource = resourceLoader.getResource("classpath:test-pages/page" + id + ".html");
        if (!resource.exists()) {
            return ResponseEntity.notFound().build();
        }

        String body = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
        return ResponseEntity.ok(body);
    }
}
