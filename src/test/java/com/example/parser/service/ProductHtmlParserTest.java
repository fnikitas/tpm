package com.example.parser.service;

// Unit-тест извлечения title/description/price из HTML.
import com.example.parser.util.JsonLdExtractor;
import com.example.parser.util.ParsedProductData;
import com.example.parser.util.PriceExtractor;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProductHtmlParserTest {

    @Test
    void shouldExtractTitleDescriptionAndPrice() {
        String html = """
                <!doctype html>
                <html>
                <head>
                  <title>Тестовый товар</title>
                  <meta name="description" content="Тестовое описание">
                  <script type="application/ld+json">
                    {
                      "@context":"https://schema.org",
                      "@type":"Product",
                      "offers":{
                        "@type":"Offer",
                        "price":"1999.99",
                        "priceCurrency":"USD"
                      }
                    }
                  </script>
                </head>
                <body>
                  <h1>Заголовок по умолчанию</h1>
                </body>
                </html>
                """;

        JsonLdExtractor jsonLdExtractor = new JsonLdExtractor(new ObjectMapper());
        PriceExtractor priceExtractor = new PriceExtractor(jsonLdExtractor);
        ProductHtmlParser parser = new ProductHtmlParser(priceExtractor, jsonLdExtractor);

        ParsedProductData parsed = parser.parse(html, "http://localhost/test");

        assertThat(parsed.title()).isEqualTo("Тестовый товар");
        assertThat(parsed.shortDescription()).isEqualTo("Тестовое описание");
        assertThat(parsed.price()).isNotNull();
        assertThat(parsed.price()).isEqualByComparingTo("1999.99");
        assertThat(parsed.currency()).isEqualTo("USD");
    }
}
