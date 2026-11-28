package com.worketa.modules.appversion.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AppVersionController {

    private static final String APK_URL =
            "https://github.com/shivamj-0303/worketa-mobile-app/releases/latest/download/worketa.apk";

    private final String minVersion;

    public AppVersionController(@Value("${APP_MIN_VERSION:1.2.1}") String minVersion) {
        this.minVersion = minVersion;
    }

    @GetMapping("/app-version")
    public AppVersionInfo getAppVersion() {
        return new AppVersionInfo(minVersion, minVersion, APK_URL, true);
    }

    public record AppVersionInfo(
            String minVersion,
            String latestVersion,
            String apkUrl,
            boolean forceUpdate
    ) {}
}