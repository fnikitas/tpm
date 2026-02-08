package com.example.parser.dto.requests;

// Входной DTO для пакетной задачи: список URL и флаг force.
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.validator.constraints.URL;

public class CreateTaskRequest {

    @NotEmpty(message = "Список urls не должен быть пустым")
    private List<@NotBlank(message = "URL не должен быть пустой строкой")
            @URL(message = "Некорректный формат URL") String> urls = new ArrayList<>();

    private boolean force;

    public List<String> getUrls() {
        return urls;
    }

    public void setUrls(List<String> urls) {
        this.urls = urls;
    }

    public boolean isForce() {
        return force;
    }

    public void setForce(boolean force) {
        this.force = force;
    }
}
