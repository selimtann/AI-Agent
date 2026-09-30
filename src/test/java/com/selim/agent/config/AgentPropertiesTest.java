package com.selim.agent.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AgentPropertiesTest {

    @Test
    void acceptsOnlyLocalServiceAddresses() {
        AgentProperties properties = new AgentProperties(
                "http://127.0.0.1:1234",
                "qwen_qwen3.5-9b",
                "http://localhost:8080"
        );

        assertThatCode(properties::validate).doesNotThrowAnyException();
    }

    @Test
    void rejectsRemoteDashboardAddress() {
        AgentProperties properties = new AgentProperties(
                "http://127.0.0.1:1234",
                "qwen_qwen3.5-9b",
                "https://example.com"
        );

        assertThatThrownBy(properties::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("yerel");
    }
}
