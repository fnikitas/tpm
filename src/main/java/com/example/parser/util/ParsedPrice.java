package com.example.parser.util;

// Результат извлечения цены и валюты.
import java.math.BigDecimal;

public record ParsedPrice(BigDecimal price, String currency) {
}
