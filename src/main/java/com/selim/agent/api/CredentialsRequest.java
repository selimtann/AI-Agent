package com.selim.agent.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CredentialsRequest(
        @NotBlank(message = "API kullanıcı adı boş bırakılamaz.")
        @Size(max = 50, message = "API kullanıcı adı en fazla 50 karakter olabilir.")
        String username,

        @NotBlank(message = "API şifresi boş bırakılamaz.")
        @Size(max = 200, message = "API şifresi çok uzun.")
        String password
) {
}
