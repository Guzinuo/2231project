package com.nexusmind.notes;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small, dependency-free Markdown subset for the Notes preview. */
public final class NotesMarkdownSupport {
    private static final Pattern WIKI_LINK = Pattern.compile("\\[\\[([^\\]]+)\\]\\]");

    private NotesMarkdownSupport() { }

    /** Returns wiki-link titles in document order, retaining repeats for diagnostics. */
    public static List<String> wikiLinkTitles(String markdown) {
        List<String> titles = new ArrayList<>();
        if (markdown == null || markdown.isEmpty()) return titles;
        Matcher matcher = WIKI_LINK.matcher(markdown);
        while (matcher.find()) {
            String title = matcher.group(1).trim();
            if (!title.isEmpty()) titles.add(title);
        }
        return titles;
    }

    /** Distinct unresolved titles, preserving the first spelling in the source note. */
    public static List<String> missingWikiLinkTitles(String markdown, Collection<String> existingTitles) {
        Set<String> existing = new HashSet<>();
        if (existingTitles != null) {
            for (String title : existingTitles) {
                if (title != null) existing.add(title.trim().toLowerCase(Locale.ROOT));
            }
        }
        Map<String, String> missing = new LinkedHashMap<>();
        for (String title : wikiLinkTitles(markdown)) {
            String key = title.toLowerCase(Locale.ROOT);
            if (!existing.contains(key)) missing.putIfAbsent(key, title);
        }
        return new ArrayList<>(missing.values());
    }

    /** Workspace-wide distinct unresolved references plus supplied deleted titles.
     * An active note of the same title clears its missing status, not its recycle-bin snapshot. */
    public static List<String> workspaceMissingNoteTitles(Collection<String> markdowns,
            Collection<String> existingTitles, Collection<String> deletedTitles) {
        Set<String> existing = new HashSet<>();
        if (existingTitles != null) {
            for (String title : existingTitles) {
                if (title != null) existing.add(title.trim().toLowerCase(Locale.ROOT));
            }
        }
        Map<String, String> missing = new LinkedHashMap<>();
        if (deletedTitles != null) {
            for (String title : deletedTitles) {
                if (title == null || title.isBlank()) continue;
                String key = title.trim().toLowerCase(Locale.ROOT);
                if (!existing.contains(key)) missing.putIfAbsent(key, title.trim());
            }
        }
        if (markdowns != null) {
            for (String markdown : markdowns) {
                for (String title : missingWikiLinkTitles(markdown, existingTitles)) {
                    missing.putIfAbsent(title.toLowerCase(Locale.ROOT), title);
                }
            }
        }
        return new ArrayList<>(missing.values());
    }

    /** Renders a conservative Markdown subset. Raw HTML is always escaped. */
    public static String render(String markdown) {
        if (markdown == null || markdown.isEmpty()) return "<p></p>";
        StringBuilder html = new StringBuilder();
        StringBuilder paragraph = new StringBuilder();
        boolean inList = false;
        boolean inCode = false;
        for (String line : markdown.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1)) {
            if (line.startsWith("```") ) {
                flushParagraph(html, paragraph);
                if (inList) { html.append("</ul>"); inList = false; }
                html.append(inCode ? "</code></pre>" : "<pre><code>");
                inCode = !inCode;
                continue;
            }
            if (inCode) {
                html.append(escape(line)).append('\n');
                continue;
            }
            if (line.isBlank()) {
                flushParagraph(html, paragraph);
                if (inList) { html.append("</ul>"); inList = false; }
                continue;
            }
            Matcher heading = Pattern.compile("^(#{1,6})\\s+(.+)$").matcher(line);
            if (heading.matches()) {
                flushParagraph(html, paragraph);
                if (inList) { html.append("</ul>"); inList = false; }
                int level = heading.group(1).length();
                html.append("<h").append(level).append('>')
                    .append(inline(heading.group(2)))
                    .append("</h").append(level).append('>');
                continue;
            }
            Matcher item = Pattern.compile("^\\s*[-*+]\\s+(.+)$").matcher(line);
            if (item.matches()) {
                flushParagraph(html, paragraph);
                if (!inList) { html.append("<ul>"); inList = true; }
                html.append("<li>").append(inline(item.group(1))).append("</li>");
                continue;
            }
            if (inList) { html.append("</ul>"); inList = false; }
            if (paragraph.length() > 0) paragraph.append(' ');
            paragraph.append(line);
        }
        flushParagraph(html, paragraph);
        if (inList) html.append("</ul>");
        if (inCode) html.append("</code></pre>");
        return html.toString();
    }

    private static void flushParagraph(StringBuilder html, StringBuilder paragraph) {
        if (paragraph.length() == 0) return;
        html.append("<p>").append(inline(paragraph.toString())).append("</p>");
        paragraph.setLength(0);
    }

    private static String inline(String text) {
        String escaped = escape(text);
        escaped = escaped.replaceAll("`([^`]+)`", "<code>$1</code>");
        escaped = escaped.replaceAll("\\*\\*([^*]+)\\*\\*", "<strong>$1</strong>");
        escaped = escaped.replaceAll("(?<!\\*)\\*([^*]+)\\*(?!\\*)", "<em>$1</em>");
        return WIKI_LINK.matcher(escaped).replaceAll("<span class=\\\"wiki-link\\\">$1</span>");
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
