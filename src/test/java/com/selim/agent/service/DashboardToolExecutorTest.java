package com.selim.agent.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.selim.agent.exception.AgentException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DashboardToolExecutorTest {

    private DashboardApiClient dashboardApiClient;
    private DashboardToolExecutor executor;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        dashboardApiClient = mock(DashboardApiClient.class);
        when(dashboardApiClient.get(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(objectMapper.createObjectNode());
        executor = new DashboardToolExecutor(dashboardApiClient, objectMapper);
    }

    @Test
    void exposesOnlyExpectedReadTools() {
        Set<String> names = executor.allowedToolNames();

        assertThat(names).containsExactlyInAnyOrder(
                "get_dashboard_stats",
                "list_lines",
                "get_line",
                "list_line_barcodes",
                "list_barcodes",
                "list_plcs",
                "get_plc"
        );
        assertThat(names).noneMatch(name ->
                name.contains("create")
                        || name.contains("update")
                        || name.contains("delete")
                        || name.contains("write")
        );
    }

    @Test
    void toolDefinitionsMatchAllowedNames() {
        ArrayNode definitions = executor.definitions();

        assertThat(definitions).hasSize(7);
        assertThat(definitions)
                .extracting(node -> node.path("function").path("name").asText())
                .containsExactlyInAnyOrderElementsOf(executor.allowedToolNames());
    }

    @Test
    void rejectsUnknownOrWriteTool() {
        assertThatThrownBy(() -> executor.execute("delete_plc", "{}"))
                .isInstanceOf(AgentException.class)
                .hasMessageContaining("izin verilmeyen");
    }

    @Test
    void buildsFilteredBarcodeGetPath() {
        executor.execute(
                "list_barcodes",
                "{\"page\":1,\"size\":25,\"status\":\"ERROR\",\"line_id\":\"LINE 1\"}"
        );

        verify(dashboardApiClient).get(
                "/api/v1/barcodes?page=1&size=25&status=ERROR&lineId=LINE+1"
        );
    }
}
