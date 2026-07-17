package com.lysachenko.ui.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final String realtimeMode;
    private final String sessionApiBasePath;
    private final String sessionWebsocketUrl;

    public HomeController(
            @Value("${feature.realtime.mode:none}") String realtimeMode,
            @Value("${ui.session-api-base-path}") String sessionApiBasePath,
            @Value("${ui.session-websocket-url}") String sessionWebsocketUrl
    ) {
        this.realtimeMode = realtimeMode;
        this.sessionApiBasePath = sessionApiBasePath;
        this.sessionWebsocketUrl = sessionWebsocketUrl;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("realtimeMode", realtimeMode);
        model.addAttribute("sessionApiBasePath", sessionApiBasePath);
        model.addAttribute("sessionWebsocketUrl", sessionWebsocketUrl);
        return "index";
    }
}
