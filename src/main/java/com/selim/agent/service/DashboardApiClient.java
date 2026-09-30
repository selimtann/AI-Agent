package com.selim.agent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.selim.agent.config.AgentProperties;
import com.selim.agent.exception.AgentException;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;

@Component
public class DashboardApiClient {

    private static final int MAX_RESPONSE_CHARACTERS = 2_000_000;

    private final LocalHttpTransport httpTransport;
    private final ObjectMapper objectMapper;
    private final AgentProperties properties;
    private final CredentialStore credentialStore;

    public DashboardApiClient(
            ObjectMapper objectMapper,
            AgentProperties properties,
            CredentialStore credentialStore,
            LocalHttpTransport httpTransport
    ) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.credentialStore = credentialStore;
        this.httpTransport = httpTransport;
    }

    public JsonNode get(String relativePath) {
        return getWithCredentials(relativePath, credentialStore.require());
    }

    public JsonNode testCredentials(String username, String password) {
        return getWithCredentials(
                "/api/v1/dashboard/stats",
                new CredentialStore.DashboardCredentials(username.trim(), password)
        );
    }

    public boolean isReachableWithConfiguredCredentials() {
        CredentialStore.DashboardCredentials credentials = credentialStore.currentOrNull();
        if (credentials == null) {
            return false;
        }
        try {
            getWithCredentials("/api/v1/dashboard/stats", credentials);
            return true;
        } catch (AgentException exception) {
            return false;
        }
    }

    private JsonNode getWithCredentials(
            String relativePath,
            CredentialStore.DashboardCredentials credentials
    ) {
        URI target = buildAllowedUri(relativePath);
        String basicValue = credentials.username() + ":" + credentials.password();
        String authorization = "Basic " + Base64.getEncoder().encodeToString(
                basicValue.getBytes(StandardCharsets.UTF_8)
        );

        try {
            LocalHttpTransport.Response response = httpTransport.get(
                    target,
                    Map.of(
                            "Accept", "application/json",
                            "Authorization", authorization
                    ),
                    Duration.ofSeconds(15),
                    MAX_RESPONSE_CHARACTERS
            );

            if (response.statusCode() == 401) {
                throw new AgentException("Dashboard API kullanıcı adı veya şifresi hatalı.");
            }
            if (response.statusCode() == 403) {
                throw new AgentException("Dashboard API hesabının bu veriyi okuma yetkisi yok.");
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new AgentException("Dashboard API HTTP " + response.statusCode() + " döndürdü.");
            }
            JsonNode root = objectMapper.readTree(response.body());
            if (!root.path("success").asBoolean(false)) {
                String error = root.path("error").asText("Dashboard API isteği başarısız oldu.");
                throw new AgentException(error);
            }
            return root.path("data");
        } catch (AgentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new AgentException(
                    "Dashboard API'ye ulaşılamadı. Dashboard'un 8080 portunda çalıştığını kontrol edin.",
                    exception
            );
        }
    }

    private URI buildAllowedUri(String relativePath) {
        if (relativePath == null
                || !relativePath.startsWith("/api/v1/")
                || relativePath.contains("..")
                || relativePath.contains("\\")
                || relativePath.contains("://")) {
            throw new AgentException("İzin verilmeyen Dashboard API yolu.");
        }

        URI target = properties.dashboardBaseUrl().resolve(relativePath);
        URI base = properties.dashboardBaseUrl();
        boolean sameOrigin = equalsIgnoreCase(base.getScheme(), target.getScheme())
                && equalsIgnoreCase(base.getHost(), target.getHost())
                && effectivePort(base) == effectivePort(target);

        if (!sameOrigin) {
            throw new AgentException("Dashboard API isteği yerel sunucu dışına çıkamaz.");
        }
        return target;
    }

    private static int effectivePort(URI uri) {
        if (uri.getPort() >= 0) {
            return uri.getPort();
        }
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }

    private static boolean equalsIgnoreCase(String first, String second) {
        return first != null && second != null && first.equalsIgnoreCase(second);
    }
}
