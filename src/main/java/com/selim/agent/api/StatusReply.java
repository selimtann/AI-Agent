package com.selim.agent.api;

public record StatusReply(
        boolean lmStudioReachable,
        boolean dashboardCredentialsConfigured,
        boolean dashboardReachable,
        String model
) {
}
