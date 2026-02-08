package com.example.parser.service;

// Извлечение полей товара из HTML документа через Jsoup.
import com.example.parser.util.DateParser;
import com.example.parser.util.JsonLdExtractor;
import com.example.parser.util.ParsedPrice;
import com.example.parser.util.ParsedProductData;
import com.example.parser.util.PriceExtractor;
import java.time.LocalDateTime;
import java.util.Optional;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

@Component
public class ProductHtmlParser {

    private final PriceExtractor priceExtractor;
    private final JsonLdExtractor jsonLdExtractor;

    public ProductHtmlParser(PriceExtractor priceExtractor, JsonLdExtractor jsonLdExtractor) {
        this.priceExtractor = priceExtractor;
        this.jsonLdExtractor = jsonLdExtractor;
    }

    public ParsedProductData parse(String html, String sourceUrl) {
        Document document = Jsoup.parse(html == null ? "" : html, sourceUrl);

        String title = firstNotBlank(
                document.title(),
                contentBySelector(document, "meta[property=og:title]"),
                textBySelector(document, "h1"),
                sourceUrl
        );

        String description = firstNotBlank(
                contentBySelector(document, "meta[name=description]"),
                contentBySelector(document, "meta[property=og:description]"),
                textBySelector(document, "p"),
                "Описание не найдено"
        );

        Optional<ParsedPrice> parsedPrice = priceExtractor.extract(document);
        LocalDateTime publishDate = extractPublishDate(document).orElse(null);

        return new ParsedProductData(
                title,
                description,
                parsedPrice.map(ParsedPrice::price).orElse(null),
                parsedPrice.map(ParsedPrice::currency).orElse(null),
                publishDate
        );
    }

    private Optional<LocalDateTime> extractPublishDate(Document document) {
        Optional<LocalDateTime> metaDate = DateParser.parseDateTime(
                contentBySelector(document, "meta[property=article:published_time]")
        );
        if (metaDate.isPresent()) {
            return metaDate;
        }

        Element timeElement = document.selectFirst("time[datetime]");
        if (timeElement != null) {
            Optional<LocalDateTime> timeDate = DateParser.parseDateTime(firstNotBlank(
                    timeElement.attr("datetime"),
                    timeElement.text()
            ));
            if (timeDate.isPresent()) {
                return timeDate;
            }
        }

        return jsonLdExtractor.extractDatePublished(document);
    }

    private String contentBySelector(Document document, String selector) {
        Element element = document.selectFirst(selector);
        if (element == null) {
            return null;
        }
        return firstNotBlank(element.attr("content"), element.text());
    }

    private String textBySelector(Document document, String selector) {
        Element element = document.selectFirst(selector);
        return element == null ? null : firstNotBlank(element.text());
    }

    private String firstNotBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}
