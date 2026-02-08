package com.example.parser.service;

// Преобразование сущности ProductSnapshot в DTO ответа.
import com.example.parser.dto.responses.AnswerItemResponse;
import com.example.parser.model.ProductSnapshot;
import org.springframework.stereotype.Component;

@Component
public class SnapshotMapper {

    public AnswerItemResponse toResponse(ProductSnapshot snapshot) {
        return new AnswerItemResponse(
                snapshot.getId(),
                snapshot.getSource() == null ? null : snapshot.getSource().getUrl(),
                snapshot.getTitle(),
                snapshot.getShortDescription(),
                snapshot.getPrice(),
                snapshot.getCurrency(),
                snapshot.getPublishDate(),
                snapshot.getParsedAt(),
                snapshot.getStatus(),
                snapshot.getError()
        );
    }
}
