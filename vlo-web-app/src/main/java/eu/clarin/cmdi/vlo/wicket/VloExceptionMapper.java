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

import org.apache.wicket.Application;
import org.apache.wicket.DefaultExceptionMapper;
import org.apache.wicket.core.request.handler.ComponentNotFoundException;
import org.apache.wicket.core.request.handler.IPageRequestHandler;
import org.apache.wicket.core.request.handler.PageProvider;
import org.apache.wicket.request.IRequestHandler;
import org.apache.wicket.request.cycle.PageRequestHandlerTracker;
import org.apache.wicket.request.cycle.RequestCycle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Exception mapper that handles some exceptions gracefully instead of
 * showing the internal error page.
 *
 * Requires a {@link PageRequestHandlerTracker} among the request cycle
 * listeners.
 */
public class VloExceptionMapper extends DefaultExceptionMapper {

    private static final Logger logger = LoggerFactory.getLogger(VloExceptionMapper.class);

    @Override
    protected IRequestHandler mapExpectedExceptions(Exception e, Application application) {
        if (e instanceof ComponentNotFoundException) {
            // a click in an outdated copy of the page; re-render the page in its current state, as Wicket
            // does for stale pages
            final IPageRequestHandler pageHandler = PageRequestHandlerTracker.getFirstHandler(RequestCycle.get());
            if (pageHandler != null && pageHandler.isPageInstanceCreated()) {
                logger.info("Re-rendering page: {}", e.getMessage());
                return createPageRequestHandler(new PageProvider(pageHandler.getPage()));
            }
        }
        return super.mapExpectedExceptions(e, application);
    }

}
