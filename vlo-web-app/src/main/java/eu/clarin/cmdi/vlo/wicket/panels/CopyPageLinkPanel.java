/*
 * Copyright (C) 2014 CLARIN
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
package eu.clarin.cmdi.vlo.wicket.panels;

import eu.clarin.cmdi.vlo.config.VloConfig;
import eu.clarin.cmdi.vlo.wicket.model.BooleanOptionsModel;
import java.util.Optional;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.behavior.AttributeAppender;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.http.handler.RedirectRequestHandler;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.apache.wicket.util.encoding.UrlEncoder;

/**
 * A panel with two components:
 * <ul>
 * <li>A dropdown menu with various share options</li>
 * <li>A feedback link for the current page (base URL taken from {@link VloConfig#getFeedbackFromUrl()
 * })</li>
 * </ul>
 *
 * @author twagoo
 */
public class CopyPageLinkPanel extends Panel {

    @SpringBean
    private VloConfig vloConfig;

    private final IModel<String> linkModel;
    private final IModel<String> linkWithQueryModel;
    private final IModel<String> pageTitleModel;

    public CopyPageLinkPanel(String id, final IModel<String> linkModel, final IModel<String> pageTitleModel) {
        this(id, linkModel, null, pageTitleModel);
    }

    /**
     * @param linkWithQueryModel optional extra link that includes the
     * search query and selection
     */
    public CopyPageLinkPanel(String id, final IModel<String> linkModel, final IModel<String> linkWithQueryModel, final IModel<String> pageTitleModel) {
        super(id);
        this.linkModel = linkModel;
        this.linkWithQueryModel = linkWithQueryModel;
        this.pageTitleModel = pageTitleModel != null ? pageTitleModel : new Model<>(null);

        final IModel<Boolean> dropDownForcedOpen = Model.of(false);

        final TextField<String> withoutQuery = new TextField<>("urlInputField", linkModel);
        final WebMarkupContainer withQuery = new WebMarkupContainer("withQuery") {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                // offer the extra link only if it differs from the main no-query one
                setVisible(linkWithQueryModel != null
                        && linkWithQueryModel.getObject() != null
                        && !linkWithQueryModel.getObject().equals(linkModel.getObject()));
            }
        };
        final IModel<String> withQueryFieldModel = linkWithQueryModel != null ? linkWithQueryModel : new Model<>();
        withQuery.add(new TextField<>("urlWithQueryInputField", withQueryFieldModel));

        final WebMarkupContainer shareMenu = new WebMarkupContainer("dropDown");
        shareMenu.add(new Link("dropDownButton") {
            @Override
            public void onClick() {
                dropDownForcedOpen.setObject(!dropDownForcedOpen.getObject());
            }

        });
        shareMenu.add(withoutQuery);
        shareMenu.add(withQuery);
        shareMenu.add(new AttributeAppender("class", new BooleanOptionsModel<String>(dropDownForcedOpen, Model.of("open"), Model.of("")), " "));
        add(shareMenu);

        // feedback link
        add(new Link("feedback") {

            @Override
            public void onClick() {
                // construct a feedback URL; this takes the current page URL as a parameter
                // (needs to be URL encoded)
                final String thisPageUrlParam = UrlEncoder.QUERY_INSTANCE.encode(linkModel.getObject(), "UTF-8");
                final String feedbackUrl = vloConfig.getFeedbackFromUrl() + thisPageUrlParam;
                // tell Wicket to redirect to the constructed feedback URL
                getRequestCycle().scheduleRequestHandlerAfterCurrent(new RedirectRequestHandler(feedbackUrl));
            }
        });
    }

    protected void onChange(Optional<AjaxRequestTarget> target) {
        target.ifPresent(t -> {
            t.add(getPage());
        });
    }

    @Override
    public void detachModels() {
        super.detachModels();
        if (linkModel != null) {
            linkModel.detach();
        }
        if (linkWithQueryModel != null) {
            linkWithQueryModel.detach();
        }
        if (pageTitleModel != null) {
            pageTitleModel.detach();
        }
    }

}
