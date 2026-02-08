package com.example.parser.service;

// Оркестрация этапов: загрузить страницу и извлечь данные.
import com.example.parser.util.ParsedProductData;
import org.springframework.stereotype.Service;

@Service
public class ParsingService {

    private final FetchService fetchService;
    private final ProductHtmlParser productHtmlParser;

    public ParsingService(FetchService fetchService, ProductHtmlParser productHtmlParser) {
        this.fetchService = fetchService;
        this.productHtmlParser = productHtmlParser;
    }

    public ParsedProductData parseUrl(String url) {
        String html = fetchService.fetchHtml(url);
        return productHtmlParser.parse(html, url);
    }
}
