package com.worketa.common.security;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.ServletException;

class AppVersionFilterTest {

    private AppVersionFilter filter;

    @BeforeEach
    void setUp() {
        filter = new AppVersionFilter(new ObjectMapper(), "1.2.1");
    }

    @Test
    void rejectsRequestsWithoutVersionHeader() throws ServletException, IOException {
        MockHttpServletRequest request = apiRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        filter.doFilter(request, response, (ignoredRequest, ignoredResponse) ->
                continued.set(true));

        assertFalse(continued.get());
        assertEquals(426, response.getStatus());
    }

    @Test
    void rejectsOlderVersionWithUpgradeDetails() throws ServletException, IOException {
        MockHttpServletRequest request = apiRequest();
        request.addHeader("X-App-Version", "v1.1.99");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        filter.doFilter(request, response, (ignoredRequest, ignoredResponse) ->
                continued.set(true));

        assertFalse(continued.get());
        assertEquals(426, response.getStatus());
        assertEquals("1.2.1", response.getHeader("X-Min-App-Version"));
        assertTrue(response.getContentAsString().contains("\"forceUpdate\":true"));
    }

    @Test
    void comparesNumericVersionPartsRatherThanStrings() throws ServletException, IOException {
        MockHttpServletRequest request = apiRequest();
        request.addHeader("X-App-Version", "1.10.0");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        filter.doFilter(request, response, (ignoredRequest, ignoredResponse) ->
                continued.set(true));

        assertTrue(continued.get());
        assertEquals(200, response.getStatus());
    }

    @Test
    void rejectsMalformedMobileVersion() throws ServletException, IOException {
        MockHttpServletRequest request = apiRequest();
        request.addHeader("X-App-Version", "1.3");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (ignoredRequest, ignoredResponse) -> {
            throw new AssertionError("Malformed version must be rejected");
        });

        assertEquals(426, response.getStatus());
    }

    private static MockHttpServletRequest apiRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/employees");
        request.setServletPath("/api/v1/employees");
        return request;
    }
}