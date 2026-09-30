package com.selim.agent.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.selim.agent.api.ChatReply;
import com.selim.agent.api.ChatRequest;
import com.selim.agent.exception.AgentException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgentServiceTest {

    @Test
    void executesReadToolAndReturnsFinalTurkishAnswer() {
        ObjectMapper objectMapper = new ObjectMapper();
        CredentialStore credentialStore = mock(CredentialStore.class);
        DashboardToolExecutor toolExecutor = mock(DashboardToolExecutor.class);
        LmStudioClient lmStudioClient = mock(LmStudioClient.class);

        when(credentialStore.require()).thenReturn(
                new CredentialStore.DashboardCredentials("agent", "secret")
        );
        when(toolExecutor.definitions()).thenReturn(objectMapper.createArrayNode());
        when(toolExecutor.execute("get_dashboard_stats", "{}"))
                .thenReturn(objectMapper.createObjectNode().put("totalLines", 5));

        when(lmStudioClient.complete(
                anyString(),
                any(),
                any(),
                nullable(String.class),
                any(Boolean.class)
        )).thenReturn(
                new LmStudioClient.Completion(
                        "resp-1",
                        "",
                        List.of(new LmStudioClient.ToolCall(
                                "call-1",
                                "get_dashboard_stats",
                                "{}"
                        ))
                ),
                new LmStudioClient.Completion(
                        "resp-2",
                        "Dashboard'da toplam 5 üretim hattı bulunuyor.",
                        List.of()
                )
        );

        AgentService service = new AgentService(
                objectMapper,
                credentialStore,
                toolExecutor,
                lmStudioClient
        );

        ChatReply reply = service.chat(new ChatRequest(
                "Toplam kaç üretim hattı var?",
                List.of()
        ));

        assertThat(reply.success()).isTrue();
        assertThat(reply.answer()).contains("5 üretim hattı");
        assertThat(reply.toolsUsed()).containsExactly("get_dashboard_stats");
        verify(toolExecutor).execute("get_dashboard_stats", "{}");
        verify(lmStudioClient).complete(
                anyString(),
                any(),
                any(),
                nullable(String.class),
                org.mockito.ArgumentMatchers.eq(true)
        );
        verify(lmStudioClient).complete(
                anyString(),
                any(),
                any(),
                org.mockito.ArgumentMatchers.eq("resp-1"),
                org.mockito.ArgumentMatchers.eq(false)
        );
    }

    @Test
    void rejectsAnswerWhenModelDoesNotUseADataTool() {
        ObjectMapper objectMapper = new ObjectMapper();
        CredentialStore credentialStore = mock(CredentialStore.class);
        DashboardToolExecutor toolExecutor = mock(DashboardToolExecutor.class);
        LmStudioClient lmStudioClient = mock(LmStudioClient.class);

        when(credentialStore.require()).thenReturn(
                new CredentialStore.DashboardCredentials("agent", "secret")
        );
        when(toolExecutor.definitions()).thenReturn(objectMapper.createArrayNode());
        when(lmStudioClient.complete(
                anyString(),
                any(),
                any(),
                nullable(String.class),
                org.mockito.ArgumentMatchers.eq(true)
        )).thenReturn(new LmStudioClient.Completion(
                "resp-unverified",
                "Toplam 4.872 barkod var.",
                List.of()
        ));

        AgentService service = new AgentService(
                objectMapper,
                credentialStore,
                toolExecutor,
                lmStudioClient
        );

        assertThatThrownBy(() -> service.chat(new ChatRequest(
                "Kaç barkod var?",
                List.of()
        )))
                .isInstanceOf(AgentException.class)
                .hasMessageContaining("doğrulanmamış cevap");
    }
}
