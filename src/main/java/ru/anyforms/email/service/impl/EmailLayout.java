package ru.anyforms.email.service.impl;

import org.springframework.stereotype.Component;
import ru.anyforms.email.model.EmailType;

import java.util.Locale;

/**
 * Стандартный шаблон письма anyforms: белая карточка на сером фоне, тема заголовком, внизу логотип.
 * У {@link EmailType#MARKETING} в подвале ещё строка отписки — NotiSend подставляет ссылку вместо
 * {@code [%unsubscribe_link%]}. Письмо, которое пришло целым HTML-документом, остаётся как есть:
 * у таких свой макет и подвал.
 */
@Component
class EmailLayout {

    static final String LOGO = "https://storage.yandexcloud.net/anyforms/utils/logos/logo-black-long-nobackground.png";
    static final String UNSUBSCRIBE_LINK = "[%unsubscribe_link%]";

    String wrap(EmailType type, String subject, String html) {
        if (isDocument(html)) {
            return html;
        }
        String title = escape(subject);
        return """
                <!DOCTYPE html>
                <html lang="ru">
                <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <meta name="color-scheme" content="light only">
                <title>%s</title>
                <style>
                  @media (max-width: 620px) { .px { padding-left: 20px !important; padding-right: 20px !important; } }
                  .content p { margin: 0 0 14px; }
                  .content a { color: #111111; }
                </style>
                </head>
                <body style="margin:0;padding:0;background:#ececec;">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="background:#ececec;">
                <tr><td align="center" style="padding:24px 10px;">
                <table role="presentation" width="600" cellpadding="0" cellspacing="0" border="0" style="width:100%%;max-width:600px;background:#ffffff;border-radius:24px;overflow:hidden;font-family:Arial,Helvetica,sans-serif;color:#111111;">
                <tr><td class="px" style="padding:36px 32px 0;">
                  <h1 style="margin:0;font-size:24px;line-height:1.25;font-weight:bold;color:#111111;">%s</h1>
                </td></tr>
                <tr><td class="px content" style="padding:20px 32px 22px;font-size:16px;line-height:1.6;color:#111111;">
                %s
                </td></tr>
                <tr><td class="px" align="center" style="background:#f4f4f6;padding:26px 32px;font-size:12px;line-height:1.6;color:#888888;text-align:center;">
                  <a href="https://anyforms.ru" style="text-decoration:none;"><img src="%s" width="120" alt="anyforms" style="display:block;width:120px;height:auto;border:0;outline:none;margin:0 auto;font-size:18px;font-weight:bold;color:#111111;"></a>%s
                </td></tr>
                </table>
                </td></tr>
                </table>
                </body>
                </html>
                """.formatted(title, title, html, LOGO, type == EmailType.MARKETING ? unsubscribe() : "");
    }

    private static String unsubscribe() {
        return "\n  <div style=\"margin-top:14px;\"><a href=\"" + UNSUBSCRIBE_LINK
                + "\" style=\"color:#888888;text-decoration:underline;\">Отписаться от рассылки</a></div>";
    }

    static boolean isDocument(String html) {
        String head = html.stripLeading();
        head = head.substring(0, Math.min(head.length(), 512)).toLowerCase(Locale.ROOT);
        return head.startsWith("<!doctype") || head.startsWith("<html") || head.contains("<html");
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
