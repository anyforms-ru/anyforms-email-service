package ru.anyforms.email.service.provider.impl;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlainTextTest {

    @Test
    void keepsTextAndLinksDropsMarkup() {
        String html = "<html><head><title>Т</title><style>p{color:red}</style></head><body>"
                + "<h1>Доступ открыт</h1><p>Открыт до 14&nbsp;декабря &amp; дальше.</p>"
                + "<p>Конструктор: <a href=\"https://constructor.anyforms.ru\">constructor.anyforms.ru</a>.</p>"
                + "<p><a href=\"https://anyforms.ru/constructor\">Тарифы</a><br>Вход по почте.</p>"
                + "<a href=\"https://anyforms.ru\"><img src=\"logo.png\" alt=\"anyforms\"></a></body></html>";

        assertEquals("""
                Доступ открыт

                Открыт до 14 декабря & дальше.

                Конструктор: https://constructor.anyforms.ru.

                Тарифы (https://anyforms.ru/constructor)
                Вход по почте.

                https://anyforms.ru
                """, PlainText.of(html));
    }
}
