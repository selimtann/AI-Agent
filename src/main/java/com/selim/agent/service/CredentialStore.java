package com.selim.agent.service;

import com.selim.agent.exception.AgentException;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicReference;

@Component
public class CredentialStore {

    private final AtomicReference<DashboardCredentials> credentials = new AtomicReference<>();

    public void set(String username, String password) {
        credentials.set(new DashboardCredentials(username.trim(), password));
    }

    public DashboardCredentials require() {
        DashboardCredentials value = credentials.get();
        if (value == null) {
            throw new AgentException("Önce Dashboard API kullanıcı bilgilerini bağlayın.");
        }
        return value;
    }

    public DashboardCredentials currentOrNull() {
        return credentials.get();
    }

    public boolean isConfigured() {
        return credentials.get() != null;
    }

    public void clear() {
        credentials.set(null);
    }

    public record DashboardCredentials(String username, String password) {
    }
}
