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

import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Entities;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;

/**
 * Renders descriptions that may contain HTML: a small set of formatting
 * elements and links is kept, all other markup is removed.
 */
public final class VloHtmlSanitizer {

    private static final Safelist ALLOWED = Safelist.none()
            .addTags("p", "br", "b", "i", "em", "strong", "a", "ul", "ol", "li")
            .addAttributes("a", "href")
            .addProtocols("a", "href", "http", "https", "mailto", "hdl", "doi")
            .addEnforcedAttribute("a", "rel", "nofollow");

    // values without any of the allowed tags are treated as plain text
    private static final Pattern TAG = Pattern.compile("</?(p|br|b|i|em|strong|a|ul|ol|li)(\\s[^<>]*)?/?>", Pattern.CASE_INSENSITIVE);

    private static final Document.OutputSettings OUTPUT = new Document.OutputSettings().prettyPrint(false);

    private VloHtmlSanitizer() {
    }

    /**
     * @param value value to check
     * @return whether the value has allowed HTML tags
     */
    public static boolean hasMarkup(String value) {
        return TAG.matcher(value).find();
    }

    /**
     * @param value value to render
     * @return HTML that can be written to the page; the value with the allowed
     * markups, otherwise the escaped value
     */
    public static String toSafeHtml(String value) {
        if (!hasMarkup(value)) {
            return Entities.escape(value);
        }
        final Document html = new Cleaner(ALLOWED).clean(Jsoup.parseBodyFragment(value));
        // remove empty paragraphs, such as <p>&nbsp;</p>
        html.body().select("p").forEach(p -> {
            if (p.text().replace(' ', ' ').isBlank()) {
                p.remove();
            }
        });
        return html.outputSettings(OUTPUT).body().html();
    }

    /**
     * @param value value to convert
     * @return the text content if it contains tags, otherwise the value itself
     */
    public static String toPlainText(String value) {
        return hasMarkup(value) ? Jsoup.parse(value).text() : value;
    }

}
