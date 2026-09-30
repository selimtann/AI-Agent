package com.selim.agent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.selim.agent.config.AgentProperties;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DashboardApiClientTest {

    @Test
    void sendsAuthenticatedGetAndReturnsDataOnly() {
        LocalHttpTransport transport = mock(LocalHttpTransport.class);
        when(transport.get(any(URI.class), anyMap(), any(Duration.class), anyInt()))
                .thenReturn(new LocalHttpTransport.Response(
                        200,
                        "{\"success\":true,\"data\":{\"totalLines\":5},\"error\":null}"
                ));

        AgentProperties properties = new AgentProperties(
                "http://127.0.0.1:1234",
                "qwen_qwen3.5-9b",
                "http://127.0.0.1:8080"
        );
        CredentialStore credentialStore = new CredentialStore();
        DashboardApiClient client = new DashboardApiClient(
                new ObjectMapper(),
                properties,
                credentialStore,
                transport
        );

        JsonNode data = client.testCredentials("agent-user", "secret-value");

        org.mockito.ArgumentCaptor<URI> uriCaptor =
                org.mockito.ArgumentCaptor.forClass(URI.class);
        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<Map<String, String>> headersCaptor =
                org.mockito.ArgumentCaptor.forClass(Map.class);
        verify(transport).get(
                uriCaptor.capture(),
                headersCaptor.capture(),
                any(Duration.class),
                anyInt()
        );

        String expectedBasic = "Basic " + Base64.getEncoder().encodeToString(
                "agent-user:secret-value".getBytes(StandardCharsets.UTF_8)
        );
        assertThat(uriCaptor.getValue().toString())
                .isEqualTo("http://127.0.0.1:8080/api/v1/dashboard/stats");
        assertThat(headersCaptor.getValue().get("Authorization"))
                .isEqualTo(expectedBasic);
        assertThat(data.path("totalLines").asInt()).isEqualTo(5);
    }
}
