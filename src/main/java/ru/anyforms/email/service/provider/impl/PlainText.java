package ru.anyforms.email.service.provider.impl;

import org.springframework.web.util.HtmlUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Текстовая версия HTML-письма — часть text/plain рядом с HTML. */
final class PlainText {

    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.DOTALL;
    private static final Pattern HIDDEN = Pattern.compile(
            "<(head|style|script)\\b.*?</\\1>|<div[^>]*display:\\s*none[^>]*>.*?</div>|<!--.*?-->", FLAGS);
    private static final Pattern LINK = Pattern.compile("<a\\b[^>]*href=\"([^\"]*)\"[^>]*>(.*?)</a>", FLAGS);
    private static final Pattern BREAK = Pattern.compile("<br\\s*/?>", FLAGS);
    private static final Pattern BLOCK_END = Pattern.compile("</(p|div|h[1-6]|tr|li|table)>", FLAGS);
    private static final Pattern TAG = Pattern.compile("<[^>]+>");

    private PlainText() {
    }

    static String of(String html) {
        String s = HIDDEN.matcher(html).replaceAll("");
        Matcher links = LINK.matcher(s);
        StringBuilder out = new StringBuilder();
        while (links.find()) {
            String href = HtmlUtils.htmlUnescape(links.group(1)).trim();
            String label = TAG.matcher(links.group(2)).replaceAll("").trim();
            String plainLabel = HtmlUtils.htmlUnescape(label);
            String text;
            if (!href.startsWith("http")) {
                text = label;
            } else if (plainLabel.isEmpty() || href.equals(plainLabel) || href.replaceFirst("^https?://", "").equals(plainLabel)) {
                text = href;
            } else {
                text = label + " (" + href + ")";
            }
            links.appendReplacement(out, Matcher.quoteReplacement(text));
        }
        links.appendTail(out);
        s = BREAK.matcher(out).replaceAll("\n");
        s = BLOCK_END.matcher(s).replaceAll("\n\n");
        s = HtmlUtils.htmlUnescape(TAG.matcher(s).replaceAll(""));
        s = s.replace(' ', ' ').replaceAll("[ \\t]+", " ").replaceAll(" ?\\n ?", "\n").replaceAll("\\n{3,}", "\n\n");
        return s.strip() + "\n";
    }
}
