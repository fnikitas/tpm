package com.example.parser.util;

// Внутренняя модель распарсенных полей карточки товара.
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ParsedProductData(
        String title,
        String shortDescription,
        BigDecimal price,
        String currency,
        LocalDateTime publishDate
) {
}
