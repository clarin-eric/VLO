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
package eu.clarin.cmdi.vlo.wicket;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.core.request.handler.ListenerRequestHandler;
import org.apache.wicket.core.request.handler.PageAndComponentProvider;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.request.Url;
import org.apache.wicket.request.cycle.PageRequestHandlerTracker;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.Test;

public class VloExceptionMapperTest {

    // a click in an outdated copy of the page; re-render the page in its current state, as Wicket
    // does for stale pages
    @Test
    public void testRemovedComponentRendersPage() {
        final WicketTester tester = new WicketTester(new MockApplication() {
            @Override
            protected void init() {
                super.init();
                getRequestCycleListeners().add(new PageRequestHandlerTracker());
                setExceptionMapperProvider(VloExceptionMapper::new);
            }
        });
        tester.setExposeExceptions(false);

        final TabsPage page = tester.startPage(TabsPage.class);
        final Url removedLinkUrl = tester.urlFor(
                new ListenerRequestHandler(new PageAndComponentProvider(page, page.get("panel:link"))));
        tester.clickLink("switchTab", true);
        tester.executeUrl(removedLinkUrl.toString());

        tester.assertRenderedPage(TabsPage.class);
        tester.assertInvisible("panel");
        tester.destroy();
    }

    public static class TabsPage extends WebPage implements IMarkupResourceStreamProvider {

        public TabsPage() {
            add(new WebMarkupContainer("panel").add(new Link<Void>("link") {
                @Override
                public void onClick() {
                }
            }));
            add(new AjaxLink<Void>("switchTab") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    getPage().replace(new WebMarkupContainer("panel").setVisible(false));
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body>"
                    + "<div wicket:id=\"panel\"><a wicket:id=\"link\">pid</a></div>"
                    + "<a wicket:id=\"switchTab\">switch</a>"
                    + "</body></html>");
        }
    }
}
