package com.selim.agent.api;

import java.util.List;

public record ChatReply(
        boolean success,
        String answer,
        List<String> toolsUsed
) {
}
