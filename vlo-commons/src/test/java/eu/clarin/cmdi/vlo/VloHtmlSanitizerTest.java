/*
 * Copyright (C) 2026 CLARIN
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package eu.clarin.cmdi.vlo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

public class VloHtmlSanitizerTest {

    @Test
    public void testAllowedMarkupIsKept() {
        final String sanitized = VloHtmlSanitizer.toSafeHtml("<p>A <b>bold</b>, <i>italic</i> and <em>stressed</em> text<br/>with a list:</p><ul><li>one</li></ul>");
        final String expected = "<p>A <b>bold</b>, <i>italic</i> and <em>stressed</em> text<br>with a list:</p><ul><li>one</li></ul>";
        assertEquals(expected, sanitized);
    }

    @Test
    public void testNestedListsAreKept() {
        final String sanitized = VloHtmlSanitizer.toSafeHtml("<ul><li>spoken<ol><li>Dutch</li><li>German</li></ol></li><li>written</li></ul>");
        final String expected = "<ul><li>spoken<ol><li>Dutch</li><li>German</li></ol></li><li>written</li></ul>";
        assertEquals(expected, sanitized);
    }

    @Test
    public void testOtherMarkupIsRemoved() {
        final String sanitized = VloHtmlSanitizer.toSafeHtml("<div class=\"x\"><p style=\"color:red\" onclick=\"alert(1)\">Text</p><script>alert('xss')</script></div>");
        final String expected = "<p>Text</p>";
        assertEquals(expected, sanitized);
    }

    @Test
    public void testEmptyParagraphsAreRemoved() {
        final String sanitized = VloHtmlSanitizer.toSafeHtml("<p>Text.</p><p>&nbsp;</p><p> </p><p><br></p>");
        final String expected = "<p>Text.</p>";
        assertEquals(expected, sanitized);
    }

    @Test
    public void testWrapperIsRemoved() {
        final String sanitized = VloHtmlSanitizer.toSafeHtml("<div><p>Text</p></div>");
        final String expected = "<p>Text</p>";
        assertEquals(expected, sanitized);
    }

    @Test
    public void testOnlyEmptyMarkup() {
        final String sanitized = VloHtmlSanitizer.toSafeHtml("<div><p></p></div>");
        final String expected = "";
        assertEquals(expected, sanitized);
    }

    @Test
    public void testLink() {
        final String sanitized = VloHtmlSanitizer.toSafeHtml("<a href=\"https://clarin.eu\" target=\"_blank\">CLARIN</a>");
        final String expected = "<a href=\"https://clarin.eu\" rel=\"nofollow\">CLARIN</a>";
        assertEquals(expected, sanitized);
    }

    @Test
    public void testHandleLink() {
        final String sanitized = VloHtmlSanitizer.toSafeHtml("<a href=\"hdl:11372/LRT-1\">handle</a>");
        final String expected = "<a href=\"hdl:11372/LRT-1\" rel=\"nofollow\">handle</a>";
        assertEquals(expected, sanitized);
    }

    @Test
    public void testJavascriptLinkIsRemoved() {
        final String sanitized = VloHtmlSanitizer.toSafeHtml("<a href=\"javascript:alert(1)\">click</a>");
        final String expected = "<a rel=\"nofollow\">click</a>";
        assertEquals(expected, sanitized);
    }

    @Test
    public void testPlainTextIsEscaped() {
        final String sanitized = VloHtmlSanitizer.toSafeHtml("Values with x<y and a & b");
        final String expected = "Values with x&lt;y and a &amp; b";
        assertEquals(expected, sanitized);
    }

    @Test
    public void testTagLikeTextIsEscaped() {
        final String sanitized = VloHtmlSanitizer.toSafeHtml("The <teiHeader> element");
        final String expected = "The &lt;teiHeader&gt; element";
        assertEquals(expected, sanitized);
    }

    @Test
    public void testToPlainText() {
        final String sanitized = VloHtmlSanitizer.toPlainText("<p>First.</p><p>Second.</p><b>Harmless</b><script>alert('xss')</script>");
        final String expected = "First. Second. Harmless";
        assertEquals(expected, sanitized);
    }

    @Test
    public void testToPlainTextKeepsPlainText() {
        final String sanitized = VloHtmlSanitizer.toPlainText("Values with x<y and a & b");
        final String expected = "Values with x<y and a & b";
        assertEquals(expected, sanitized);
    }

}
