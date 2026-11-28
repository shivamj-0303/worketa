package com.worketa.common.security;

import java.io.IOException;
import java.math.BigInteger;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class AppVersionFilter extends OncePerRequestFilter {

    private static final Pattern VERSION_PATTERN = Pattern.compile(
            "^[vV]?(\\d+)\\.(\\d+)\\.(\\d+)(?:[-+].*)?$"
    );
    private static final String APK_URL =
            "https://github.com/shivamj-0303/worketa-mobile-app/releases/latest/download/worketa.apk";

    private final ObjectMapper objectMapper;
    private final String minVersion;

    public AppVersionFilter(
            ObjectMapper objectMapper,
            @Value("${APP_MIN_VERSION:1.2.1}") String minVersion
    ) {
        this.objectMapper = objectMapper;
        this.minVersion = minVersion;
        if (!VERSION_PATTERN.matcher(minVersion.trim()).matches()) {
            throw new IllegalArgumentException("APP_MIN_VERSION must be a semantic version");
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return HttpMethod.OPTIONS.matches(request.getMethod())
                || path.equals("/api/app-version")
                || path.equals("/api/health")
                || path.equals("/api/v1/health")
                || path.equals("/actuator/health")
                || path.startsWith("/actuator/health/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String clientVersion = request.getHeader("X-App-Version");
        if (clientVersion == null || isOutdated(clientVersion, minVersion)) {
            response.setStatus(426);
            response.setCharacterEncoding("UTF-8");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("X-Min-App-Version", minVersion);
            response.setHeader("X-App-Update-Url", APK_URL);
            objectMapper.writeValue(response.getWriter(), Map.of(
                    "minVersion", minVersion,
                    "latestVersion", minVersion,
                    "apkUrl", APK_URL,
                    "forceUpdate", true,
                    "message", "A mandatory Worketa update is required."
            ));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private static boolean isOutdated(String clientVersion, String minimumVersion) {
        Matcher client = VERSION_PATTERN.matcher(clientVersion.trim());
        Matcher minimum = VERSION_PATTERN.matcher(minimumVersion.trim());
        if (!client.matches() || !minimum.matches()) return true;

        for (int group = 1; group <= 3; group++) {
            int comparison = new BigInteger(client.group(group))
                    .compareTo(new BigInteger(minimum.group(group)));
            if (comparison != 0) return comparison < 0;
        }
        return false;
    }
}