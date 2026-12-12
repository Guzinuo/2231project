package com.nexusmind.notes;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotesMarkdownSupportTest {
    @Test
    void extractsWikiLinkTitlesInOrderAndRetainsDuplicates() {
        assertEquals(List.of("Alpha", "Beta", "Alpha"),
            NotesMarkdownSupport.wikiLinkTitles("[[Alpha]] and [[ Beta ]]\n[[Alpha]]"));
    }

    @Test
    void rendersHeadingsListsAndInlineEmphasis() {
        String html = NotesMarkdownSupport.render("# Topic\n\n**bold** and *emphasis*\n- first\n- second");
        assertTrue(html.contains("<h1>Topic</h1>"));
        assertTrue(html.contains("<strong>bold</strong>"));
        assertTrue(html.contains("<em>emphasis</em>"));
        assertTrue(html.contains("<ul><li>first</li><li>second</li></ul>"));
    }

    @Test
    void escapesRawHtmlAndRetainsWikiLinkLabels() {
        String html = NotesMarkdownSupport.render("<script>alert('x')</script> [[Note A]]");
        assertTrue(html.contains("&lt;script&gt;"));
        assertTrue(html.contains("<span class=\"wiki-link\">Note A</span>"));
        assertTrue(!html.contains("<script>"));
    }

    @Test
    void nullAndBlankContentAreSafe() {
        assertEquals("<p></p>", NotesMarkdownSupport.render(null));
        assertEquals(List.of(), NotesMarkdownSupport.wikiLinkTitles(null));
    }
    @Test
    void deletingTargetMakesOriginalReferenceMissing() {
        String original = "Related: [[Gradient Descent]] and [[Machine Learning Overview]]";
        assertEquals(List.of(), NotesMarkdownSupport.missingWikiLinkTitles(original,
            List.of("Gradient Descent", "Machine Learning Overview")));
        assertEquals(List.of("Gradient Descent"), NotesMarkdownSupport.missingWikiLinkTitles(original,
            List.of("Machine Learning Overview")));
    }

    @Test
    void missingTitlesAreDistinctAndCaseInsensitive() {
        assertEquals(List.of("Gradient Descent", "Other"), NotesMarkdownSupport.missingWikiLinkTitles(
            "[[Gradient Descent]] [[gradient descent]] [[Other]] [[EXISTING]]", List.of("existing")));
    }

    @Test
    void recreatingTargetClearsMissingStatus() {
        assertEquals(List.of("Gradient"), NotesMarkdownSupport.missingWikiLinkTitles("[[Gradient]]", List.of()));
        assertEquals(List.of(), NotesMarkdownSupport.missingWikiLinkTitles("[[Gradient]]", List.of("gradient")));
    }
    @Test
    void workspaceFindsMissingAcrossNotesWithoutSelectingOne() {
        assertEquals(List.of("Gradient Descent", "Other"),
            NotesMarkdownSupport.workspaceMissingNoteTitles(
                List.of("[[Gradient Descent]]", "[[gradient descent]] [[Other]]"),
                List.of("Machine Learning"), List.of()));
    }

    @Test
    void deletingAnUnreferencedNoteStillShowsItsOriginalTitle() {
        assertEquals(List.of("Gradient Descent"),
            NotesMarkdownSupport.workspaceMissingNoteTitles(List.of("No links"),
                List.of("Machine Learning"), List.of("Gradient Descent")));
    }

    @Test
    void deletedAndReferencedTitleCountsOnlyOnce() {
        assertEquals(List.of("Gradient Descent"),
            NotesMarkdownSupport.workspaceMissingNoteTitles(List.of("[[gradient descent]]"),
                List.of(), List.of("Gradient Descent")));
    }

    @Test
    void recreatedTitleClearsWorkspaceMissingStatus() {
        assertEquals(List.of(), NotesMarkdownSupport.workspaceMissingNoteTitles(
            List.of("[[Gradient Descent]]"), List.of("gradient descent"),
            List.of("Gradient Descent")));
    }
}
