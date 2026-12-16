package eu.clarin.cmdi.vlo;

import com.google.common.collect.Ordering;

import de.agilecoders.wicket.core.Bootstrap;
import de.agilecoders.wicket.core.settings.BootstrapSettings;
import de.agilecoders.wicket.core.settings.ITheme;
import de.agilecoders.wicket.core.settings.SingleThemeProvider;

import eu.clarin.cmdi.vlo.config.FieldNameService;
import eu.clarin.cmdi.vlo.config.PiwikConfig;
import eu.clarin.cmdi.vlo.config.VloConfig;
import eu.clarin.cmdi.vlo.config.VloConfigWicketResource;
import eu.clarin.cmdi.vlo.service.PermalinkService;
import eu.clarin.cmdi.vlo.service.XmlTransformationService;
import eu.clarin.cmdi.vlo.service.solr.MorgueDocumentService;
import eu.clarin.cmdi.vlo.service.solr.SolrDocumentService;
import eu.clarin.cmdi.vlo.wicket.FragmentEncodingMountedMapper;
import eu.clarin.cmdi.vlo.wicket.FormatDateConverter;
import eu.clarin.cmdi.vlo.wicket.RobotAwareWebResponse;
import eu.clarin.cmdi.vlo.wicket.VloExceptionMapper;
import eu.clarin.cmdi.vlo.wicket.historyapi.HistoryApiAjaxRequestTargetListener;
import eu.clarin.cmdi.vlo.wicket.pages.AboutPage;
import eu.clarin.cmdi.vlo.wicket.pages.AllFacetValuesPage;
import eu.clarin.cmdi.vlo.wicket.pages.ContributorsPage;
import eu.clarin.cmdi.vlo.wicket.pages.ErrorPage;
import eu.clarin.cmdi.vlo.wicket.pages.FacetedSearchPage;
import eu.clarin.cmdi.vlo.wicket.pages.HelpPage;
import eu.clarin.cmdi.vlo.wicket.pages.RecordPage;
import eu.clarin.cmdi.vlo.wicket.pages.SimpleSearchPage;
import eu.clarin.cmdi.vlo.wicket.pages.VloBasePage;
import eu.clarin.cmdi.vlo.wicket.provider.FieldValueConverterProvider;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.text.DateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.function.Predicate;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.wicket.Application;
import org.apache.wicket.ConverterLocator;
import org.apache.wicket.DefaultPageManagerProvider;
import org.apache.wicket.IConverterLocator;
import org.apache.wicket.Page;
import org.apache.wicket.Session;
import org.apache.wicket.csp.CSPDirective;
import org.apache.wicket.csp.CSPDirectiveSrcValue;
import org.apache.wicket.markup.head.HeaderItem;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.pageStore.CachingPageStore;
import org.apache.wicket.pageStore.IPageStore;
import org.apache.wicket.pageStore.InSessionPageStore;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.protocol.http.servlet.ServletWebRequest;
import org.apache.wicket.request.Request;
import org.apache.wicket.request.Response;
import org.apache.wicket.request.cycle.PageRequestHandlerTracker;
import org.apache.wicket.request.http.WebRequest;
import org.apache.wicket.request.http.WebResponse;
import org.apache.wicket.request.resource.IResource;
import org.apache.wicket.request.resource.ResourceReference;
import org.apache.wicket.resource.loader.BundleStringResourceLoader;
import org.apache.wicket.spring.injection.annot.SpringComponentInjector;
import org.apache.wicket.util.lang.Bytes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import eu.clarin.cmdi.vlo.config.FacetConfigurationService;

/**
 * Application object for your web application. If you want to run this
 * application without deploying, run the Start class.
 *
 * @see eu.clarin.cmdi.Start#main(String[])
 */
public class VloWicketApplication extends WebApplication implements ApplicationContextAware {

    private final static Logger logger = LoggerFactory.getLogger(VloWicketApplication.class);

    @Inject
    private SolrDocumentService documentService;
    @Inject
    private MorgueDocumentService morgueDocumentService;
    @Inject
    private XmlTransformationService cmdiTransformationService;
    @Inject
    private FieldValueConverterProvider fieldValueConverterProvider;
    @Inject
    private FacetConfigurationService facetDescriptionService;
    @Inject
    private Map<String, Ordering<String>> fieldValueOrderings;
    @Inject
    private VloConfig vloConfig;
    @Inject
    private PiwikConfig piwikConfig;
    @Inject
    private FieldNameService fieldNameService;
    @Inject
    private PermalinkService permalinkService;
    @Inject
    private JavaScriptResources javaScriptResources;

    private ApplicationContext applicationContext;
    private String appVersionQualifier;
    private Optional<Locale> sessionLocale;

    /**
     * @return the home page of this application
     * @see org.apache.wicket.Application#getHomePage()
     */
    @Override
    public Class<SimpleSearchPage> getHomePage() {
        return SimpleSearchPage.class;
    }

    /**
     * @see org.apache.wicket.Application#init()
     */
    @Override
    public void init() {
        super.init();

        initBootstrap();

        // register global resource bundles (from .properties files)
        registerResourceBundles();

        // mount pages on URL paths
        mountPages();

        // remove the default style-src (which contains a nonce)
        getCspSettings().blocking()
                .remove(CSPDirective.STYLE_SRC)             // drop the nonce so 'unsafe-inline' takes effect
                .add(CSPDirective.STYLE_SRC, CSPDirectiveSrcValue.SELF)
                .add(CSPDirective.STYLE_SRC, CSPDirectiveSrcValue.UNSAFE_INLINE)  // allow inline style="..."
                .add(CSPDirective.STYLE_SRC, "code.jquery.com");

        // when Piwik tracking is enabled, allow the browser to send tracking
        // data to the configured Piwik host
        if (piwikConfig.isEnabled()) {
            final String piwikHost = piwikConfig.getPiwikHost();
            getCspSettings().blocking()
                    .add(CSPDirective.CONNECT_SRC, piwikHost)
                    .add(CSPDirective.IMG_SRC, piwikHost);
        }

        // when the Language Resource Switchboard popup is enabled, its script
        // (switchboardpopup.js) renders inline data: an image and embeds the
        // Switchboard in an iframe; allow both
        if (vloConfig.isLrSwitchboardPopupEnabled()) {
            final URI switchboardUri = URI.create(vloConfig.getLrSwitchboardBaseUrl());
            final String switchboardOrigin = switchboardUri.getScheme() + "://" + switchboardUri.getAuthority();
            getCspSettings().blocking()
                    .add(CSPDirective.IMG_SRC, "data:")
                    .add(CSPDirective.FRAME_SRC, switchboardOrigin);
        }

        // configure Wicket cache according to parameters set in VloConfig
        setupCache();

        // don't render comments from source in final markup
        getMarkupSettings().setStripComments(true);

        // determine version qualifier (e.g. 'beta'), which can be used to visually mark the base page
        appVersionQualifier = determineVersionQualifier();
        logger.info("Version qualifier: {}", appVersionQualifier);

        // add history API ajax request target listener for URL updates on Ajax request
        getAjaxRequestTargetListeners().add(new HistoryApiAjaxRequestTargetListener());

        // re-render the page instead of an internal error for clicks in outdated copies of a page
        getRequestCycleListeners().add(new PageRequestHandlerTracker());
        setExceptionMapperProvider(VloExceptionMapper::new);

        // fixed session locale from configuration
        sessionLocale = Optional
                .ofNullable(vloConfig.getWebAppLocale())
                // not if set to blank
                .filter(Predicate.not(String::isBlank))
                // String to Locale conversion
                .map(Locale::forLanguageTag);
    }

    private void registerResourceBundles() {
        // this listener will inject any spring beans that need to be autowired
        getComponentInstantiationListeners().add(new SpringComponentInjector(this, applicationContext));
        // register the resource of field names (used by eu.clarin.cmdi.vlo.wicket.componentsSolrFieldNameLabel)
        getResourceSettings().getStringResourceLoaders().add(new BundleStringResourceLoader("fieldNames"));
        // register the resource of resource mimetype labels
        getResourceSettings().getStringResourceLoaders().add(new BundleStringResourceLoader("mimeTypes"));
        // register the resource of resource type names and class properties
        getResourceSettings().getStringResourceLoaders().add(new BundleStringResourceLoader("resourceTypes"));
        // register the resource of license URLs (used in RecordLicenseInfoPanel)
        getResourceSettings().getStringResourceLoaders().add(new BundleStringResourceLoader("licenseUrls"));
        // register the resource of application properties (version information filtered at build time)
        getResourceSettings().getStringResourceLoaders().add(new BundleStringResourceLoader("application"));
        // register JavaScript bundle (combines  JavaScript source in a single resource to decrease number of client requests)
        getResourceBundles().addJavaScriptBundle(VloBasePage.class, "vlo-js",
                javaScriptResources.getVloFrontJS(),
                javaScriptResources.getVloHeaderJS(),
                javaScriptResources.getSyntaxHelpJS(),
                javaScriptResources.getVloFacetsJS()
        );
    }

    private void mountPages() {
        // Faceted search page (simple search is on root)
        mountPage("/search", FacetedSearchPage.class);
        // Record (query result) page. E.g. /vlo/record/abc123 or optionally /vlo/record?docId=abc123
        mountPageWithFragmentSupport("/record/#{" + VloWebAppParameters.DOCUMENT_ID + "}", RecordPage.class);
        // All facet values page (kept for compatibility with old bookmarks)
        // E.g. /vlo/values/genre?facetMinOccurs=1 (min occurs not in path 
        // because it's a filter on the facet list)
        mountPage("/values/${" + AllFacetValuesPage.SELECTED_FACET_PARAM + "}", AllFacetValuesPage.class);
        // About page
        mountPage("/about", AboutPage.class);
        // Help page
        mountPage("/help", HelpPage.class);
        // Contributors page
        mountPage("/contributors", ContributorsPage.class);
        // Error page
        mountPage("/error/${" + ErrorPage.PAGE_PARAMETER_RESPONSE_CODE + "}", ErrorPage.class);

        // Resource that exposes the contents of VloConfig.xml
        mountResource("/config/VloConfig.xml", new ResourceReference("VloConfig") {
            @Override
            public IResource getResource() {
                return new VloConfigWicketResource(vloConfig.getConfigLocation());
            }
        });
    }

    private void setupCache() {
        // configure cache by applying the vlo configuration settings to it
        final int pagesInApplicationCache = vloConfig.getPagesInApplicationCache();
        final Bytes sessionCacheSize = Bytes.kilobytes((long) vloConfig.getSessionCacheSize());
        logger.info("Configuring Wicket page store: in-memory pages={}, max size per session={}",
                pagesInApplicationCache, sessionCacheSize);

        getStoreSettings().setMaxSizePerSession(sessionCacheSize);

        // Override the default in-session cache size (1 page) with the configured value
        setPageManagerProvider(new DefaultPageManagerProvider(this) {
            @Override
            protected IPageStore newCachingStore(IPageStore pageStore) {
                return new CachingPageStore(pageStore, new InSessionPageStore(pagesInApplicationCache));
            }
        });
    }

    /**
     *
     * @return a version qualifier, either 'snapshot', 'beta' or null
     */
    private String determineVersionQualifier() {
        try (InputStream applicationPropertiesStream = getClass().getResourceAsStream("/application.properties")) {
            Properties applicationProperties = new Properties();
            applicationProperties.load(applicationPropertiesStream);
            final String version = applicationProperties.getProperty("vlo.version");
            if (version != null) {
                if (version.endsWith("-SNAPSHOT")) {
                    return "snapshot";
                } else if (version.contains("beta")) {
                    return "beta";
                }
            }
        } catch (IOException ex) {
            logger.error("Could not read application properties on init", ex);
        }
        return null;
    }

    /**
     *
     * @return the active VLO wicket application
     */
    public static VloWicketApplication get() {
        return (VloWicketApplication) Application.get();
    }

    @Override
    public Session newSession(Request request, Response response) {
        return new VloWebSession(request, sessionLocale);
    }

    /**
     * Method needed for dynamic injection of application context (as happens in
     * unit tests)
     *
     * @param applicationContext
     * @throws BeansException
     */
    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }

    @Override
    protected WebResponse newWebResponse(final WebRequest webRequest, HttpServletResponse httpServletResponse) {
        //Search engine optimisation: prevent JSESSIONID in URL for web crawlers
        return new RobotAwareWebResponse((ServletWebRequest) webRequest, httpServletResponse);
    }

    @Override
    protected IConverterLocator newConverterLocator() {
        final ConverterLocator converterLocator = (ConverterLocator) super.newConverterLocator();
        converterLocator.set(Date.class, new FormatDateConverter(DateFormat.LONG));
        return converterLocator;
    }
    

    /**
     *
     * @return a service that retrieves SolrDocuments from the attached index
     */
    public SolrDocumentService getDocumentService() {
        return documentService;
    }

    /**
     * @return a service that retrieves SolrDocuments from the morgue index
     */
    public MorgueDocumentService getMorgueDocumentService() {
        return morgueDocumentService;
    }

    /**
     *
     * @return a service that transforms CMDI documents to HTML representations
     */
    public XmlTransformationService getCmdiTransformationService() {
        return cmdiTransformationService;
    }

    public FieldValueConverterProvider getFieldValueConverterProvider() {
        return fieldValueConverterProvider;
    }

    public Map<String, Ordering<String>> getFieldValueOrderings() {
        return fieldValueOrderings;
    }

    public FacetConfigurationService getFacetDescriptionService() {
        return facetDescriptionService;
    }

    public PermalinkService getPermalinkService() {
        return permalinkService;
    }

    public String getAppVersionQualifier() {
        return appVersionQualifier;
    }

    public FieldNameService getFieldNameService() {
        return this.fieldNameService;
    }

    public JavaScriptResources getJavaScriptResources() {
        return this.javaScriptResources;
    }

    /**
     * Like {@link #mountPage(java.lang.String, java.lang.Class) }, but using
     * {@link FragmentEncodingMountedMapper}
     *
     * @param <T> type of page
     *
     * @param path the path to mount the page class on
     * @param pageClass the page class to be mounted
     * @return the mapper that provides the mount point
     *
     * @see WebApplication#mountPage(java.lang.String, java.lang.Class)
     */
    public <T extends Page> FragmentEncodingMountedMapper mountPageWithFragmentSupport(String path, Class<T> pageClass) {
        final FragmentEncodingMountedMapper mapper = new FragmentEncodingMountedMapper(path, pageClass);
        mount(mapper);
        return mapper;
    }

    public VloConfig getVloConfig() {
        return vloConfig;
    }

    private void initBootstrap() {
        Bootstrap.install(this,
                new BootstrapSettings()
                        //bootstrap CSS is provided via markup (CSS link in HTML head)
                        .setThemeProvider(new SingleThemeProvider(new ExtremeNoopTheme()))
                        .setJsResourceReference(javaScriptResources.getBootstrapJS()));
    }

    private static class ExtremeNoopTheme implements ITheme {

        @Override
        public String name() {
            return "noop-theme";
        }

        @Override
        public List<HeaderItem> getDependencies() {
            return Collections.emptyList();
        }

        @Override
        public void renderHead(IHeaderResponse response) {
        }

        @Override
        public Iterable<String> getCdnUrls() {
            return Collections.emptyList();
        }

    }

}
