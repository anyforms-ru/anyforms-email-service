package ru.anyforms.email.service.impl;

import org.junit.jupiter.api.Test;
import ru.anyforms.email.model.EmailType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmailLayoutTest {

    private final EmailLayout layout = new EmailLayout();

    @Test
    void systemLetterGetsLogoAndNoUnsubscribe() {
        String html = layout.wrap(EmailType.SYSTEM, "Подписка <оформлена>", "<p>Оплата прошла.</p>");

        assertTrue(html.startsWith("<!DOCTYPE html>"));
        assertTrue(html.contains("<p>Оплата прошла.</p>"));
        assertTrue(html.contains("Подписка &lt;оформлена&gt;</h1>"));
        assertTrue(html.contains(EmailLayout.LOGO));
        assertFalse(html.contains(EmailLayout.UNSUBSCRIBE_LINK));
        assertFalse(html.contains("Отписаться"));
    }

    @Test
    void marketingLetterGetsUnsubscribeLine() {
        String html = layout.wrap(EmailType.MARKETING, "Эфир", "<p>Ждём вас.</p>");

        assertTrue(html.contains(EmailLayout.LOGO));
        assertTrue(html.contains("href=\"" + EmailLayout.UNSUBSCRIBE_LINK + "\""));
        assertTrue(html.contains("Отписаться от рассылки"));
    }

    @Test
    void fullDocumentIsLeftAsIs() {
        String doc = "  <!DOCTYPE html>\n<html lang=\"ru\"><body><p>Код 123456</p></body></html>";
        assertEquals(doc, layout.wrap(EmailType.SYSTEM, "Код", doc));
        String xhtml = "<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML 1.0 Transitional//EN\" \"x\">\n<html xmlns=\"x\"><body/></html>";
        assertEquals(xhtml, layout.wrap(EmailType.MARKETING, "Код", xhtml));
    }
}
