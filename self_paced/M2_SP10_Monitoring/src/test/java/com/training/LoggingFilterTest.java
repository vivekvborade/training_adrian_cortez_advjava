package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LoggingFilterTest {
    private final RequestStats stats = new RequestStats();
    private final LoggingFilter filter = new LoggingFilter();
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final FilterChain chain = mock(FilterChain.class);

    @BeforeEach
    void setUp() throws Exception {
        ServletContext context = mock(ServletContext.class);
        when(context.getAttribute(RequestStats.class.getName())).thenReturn(stats);
        FilterConfig config = mock(FilterConfig.class);
        when(config.getServletContext()).thenReturn(context);
        filter.init(config);
        when(request.getMethod()).thenReturn("GET");
        when(request.getRequestURI()).thenReturn("/monitoring/home");
    }

    @Test
    void theLineHasMethodUrlStatusAndTime() {
        assertEquals("GET /monitoring/home?page=2 -> 200 in 12 ms", LoggingFilter.line("GET", "/monitoring/home", "page=2", 200, 12));
        assertEquals("POST /monitoring/logout -> 302 in 0 ms", LoggingFilter.line("POST", "/monitoring/logout", null, 302, 0));
    }

    @Test
    void lineBreaksCannotFakeAnExtraLogLine() {
        String line = LoggingFilter.line("GET", "/monitoring/home", "x=1\r\n2026-12-20 10:00:00 GET /admin -> 200", 200, 1);
        assertEquals("GET /monitoring/home?x=1??2026-12-20 10:00:00 GET /admin -> 200 -> 200 in 1 ms", line);
    }

    @Test
    void veryLongUrlsAreCut() {
        assertEquals(303, LoggingFilter.clean("a".repeat(5000)).length());
        assertEquals("short", LoggingFilter.clean("short"));
    }

    @Test
    void aNormalRequestIsTimedAndCounted() throws Exception {
        when(response.getStatus()).thenReturn(200);
        org.mockito.Mockito.doAnswer(call -> {
            Thread.sleep(60);                  // the "servlet" takes 60 ms
            return null;
        }).when(chain).doFilter(request, response);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);    // the request went on to the servlet
        assertEquals(1, stats.getRequests());
        assertTrue(stats.getSlowestMillis() >= 60, "took " + stats.getSlowestMillis());
        assertTrue(stats.getRecent().get(0).startsWith("GET /monitoring/home -> 200 in "), stats.getRecent().get(0));
    }

    @Test
    void aFailingServletIsLoggedAs500AndTheErrorStillReachesTomcat() throws Exception {
        IllegalStateException failure = new IllegalStateException("boom");
        doThrow(failure).when(chain).doFilter(request, response);
        when(response.getStatus()).thenReturn(200);     // not set yet when a servlet throws

        assertSame(failure, assertThrows(IllegalStateException.class, () -> filter.doFilter(request, response, chain)));

        assertEquals(1, stats.getServerErrors());
        assertTrue(stats.getRecent().get(0).contains("-> 500 in"), stats.getRecent().get(0));
        verify(request).setAttribute(eq(LoggingFilter.ERROR_ID), anyString());
    }

    @Test
    void itStillWorksWhenTheStatsAreMissing() throws Exception {    // no NullPointerException
        when(filter.getServletContext().getAttribute(RequestStats.class.getName())).thenReturn(null);
        when(response.getStatus()).thenReturn(404);

        filter.doFilter(request, response, chain);
    }
}
