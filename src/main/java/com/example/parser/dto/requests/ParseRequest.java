package com.example.parser.dto.requests;

// Входной DTO для разового парсинга одного URL.
import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.URL;

public class ParseRequest {

    @NotBlank(message = "URL не должен быть пустой строкой")
    @URL(message = "Некорректный формат URL")
    private String url;

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }
}
