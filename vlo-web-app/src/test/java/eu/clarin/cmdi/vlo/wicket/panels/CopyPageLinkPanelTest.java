package eu.clarin.cmdi.vlo.wicket.panels;

import eu.clarin.cmdi.vlo.config.VloSolrSpringConfig;
import eu.clarin.cmdi.vlo.wicket.AbstractWicketTest;
import org.apache.wicket.model.Model;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.support.AnnotationConfigContextLoader;

@ContextConfiguration(loader = AnnotationConfigContextLoader.class)
public class CopyPageLinkPanelTest extends AbstractWicketTest {

    private static final String WITH_QUERY_PATH = "panel:dropDown:withQuery";

    @Test
    public void testLinkWithQueryOffered() {
        getTester().startComponentInPage(new CopyPageLinkPanel("panel",
                Model.of("http://vlo/record?docId=1"),
                Model.of("http://vlo/record?docId=1&q=test"),
                null));

        getTester().assertVisible(WITH_QUERY_PATH);
        getTester().assertModelValue(WITH_QUERY_PATH + ":urlWithQueryInputField", "http://vlo/record?docId=1&q=test");
        getTester().assertModelValue("panel:dropDown:urlInputField", "http://vlo/record?docId=1");
    }

    @Test
    public void testLinkWithQueryHiddenIfSame() {
        getTester().startComponentInPage(new CopyPageLinkPanel("panel",
                Model.of("http://vlo/record?docId=1"),
                Model.of("http://vlo/record?docId=1"),
                null));

        getTester().assertInvisible(WITH_QUERY_PATH);
    }

    @Test
    public void testLinkWithQueryHiddenIfNotProvided() {
        getTester().startComponentInPage(new CopyPageLinkPanel("panel", Model.of("http://vlo/search?q=test"), null));

        getTester().assertInvisible(WITH_QUERY_PATH);
    }

    @Configuration
    @Import({VloSolrSpringConfig.class, AbstractWicketTest.WicketBaseContextConfiguration.class})
    static class ContextConfiguration {
    }

}
