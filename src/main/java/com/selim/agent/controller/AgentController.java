package com.selim.agent.controller;

import com.selim.agent.api.ChatReply;
import com.selim.agent.api.ChatRequest;
import com.selim.agent.api.CredentialsRequest;
import com.selim.agent.api.StatusReply;
import com.selim.agent.config.AgentProperties;
import com.selim.agent.service.AgentService;
import com.selim.agent.service.CredentialStore;
import com.selim.agent.service.DashboardApiClient;
import com.selim.agent.service.LmStudioClient;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AgentController {

    private final AgentService agentService;
    private final CredentialStore credentialStore;
    private final DashboardApiClient dashboardApiClient;
    private final LmStudioClient lmStudioClient;
    private final AgentProperties properties;

    public AgentController(
            AgentService agentService,
            CredentialStore credentialStore,
            DashboardApiClient dashboardApiClient,
            LmStudioClient lmStudioClient,
            AgentProperties properties
    ) {
        this.agentService = agentService;
        this.credentialStore = credentialStore;
        this.dashboardApiClient = dashboardApiClient;
        this.lmStudioClient = lmStudioClient;
        this.properties = properties;
    }

    @GetMapping("/status")
    public ResponseEntity<StatusReply> status() {
        return noStore(new StatusReply(
                lmStudioClient.isReachable(),
                credentialStore.isConfigured(),
                dashboardApiClient.isReachableWithConfiguredCredentials(),
                properties.lmStudioModel()
        ));
    }

    @PostMapping("/credentials")
    public ResponseEntity<Map<String, Object>> connect(
            @Valid @RequestBody CredentialsRequest request
    ) {
        dashboardApiClient.testCredentials(request.username(), request.password());
        credentialStore.set(request.username(), request.password());
        return noStore(Map.of(
                "success", true,
                "message", "Dashboard API bağlantısı kuruldu."
        ));
    }

    @DeleteMapping("/credentials")
    public ResponseEntity<Map<String, Object>> disconnect() {
        credentialStore.clear();
        return noStore(Map.of(
                "success", true,
                "message", "Dashboard API bilgileri bellekten temizlendi."
        ));
    }

    @PostMapping("/chat")
    public ResponseEntity<ChatReply> chat(@Valid @RequestBody ChatRequest request) {
        return noStore(agentService.chat(request));
    }

    private <T> ResponseEntity<T> noStore(T body) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(body);
    }
}
