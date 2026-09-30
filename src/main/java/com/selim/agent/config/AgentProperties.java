package com.selim.agent.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;

@Component
public class AgentProperties {

    private final URI lmStudioBaseUrl;
    private final String lmStudioModel;
    private final URI dashboardBaseUrl;

    public AgentProperties(
            @Value("${agent.lm-studio-base-url}") String lmStudioBaseUrl,
            @Value("${agent.lm-studio-model}") String lmStudioModel,
            @Value("${agent.dashboard-base-url}") String dashboardBaseUrl
    ) {
        this.lmStudioBaseUrl = normalizeBaseUrl(lmStudioBaseUrl);
        this.lmStudioModel = lmStudioModel == null ? "" : lmStudioModel.trim();
        this.dashboardBaseUrl = normalizeBaseUrl(dashboardBaseUrl);
    }

    @PostConstruct
    void validate() {
        requireLoopbackHttp(lmStudioBaseUrl, "LM Studio");
        requireLoopbackHttp(dashboardBaseUrl, "Dashboard");

        if (lmStudioModel.isBlank()) {
            throw new IllegalStateException("LM Studio model kimliği boş olamaz.");
        }
    }

    private static URI normalizeBaseUrl(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Yerel servis adresi boş olamaz.");
        }
        return URI.create(value.trim().replaceAll("/+$", ""));
    }

    private static void requireLoopbackHttp(URI uri, String serviceName) {
        String scheme = uri.getScheme();
        if (!("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
            throw new IllegalStateException(serviceName + " adresi HTTP(S) olmalıdır.");
        }
        if (uri.getHost() == null) {
            throw new IllegalStateException(serviceName + " adresinde sunucu adı bulunamadı.");
        }
        try {
            if (!InetAddress.getByName(uri.getHost()).isLoopbackAddress()) {
                throw new IllegalStateException(serviceName + " yalnızca yerel adreste çalışabilir.");
            }
        } catch (Exception exception) {
            if (exception instanceof IllegalStateException stateException) {
                throw stateException;
            }
            throw new IllegalStateException(serviceName + " adresi doğrulanamadı.", exception);
        }
    }

    public URI lmStudioBaseUrl() {
        return lmStudioBaseUrl;
    }

    public String lmStudioModel() {
        return lmStudioModel;
    }

    public URI dashboardBaseUrl() {
        return dashboardBaseUrl;
    }
}
