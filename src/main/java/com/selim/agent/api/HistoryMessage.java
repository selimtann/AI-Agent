package com.selim.agent.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record HistoryMessage(
        @NotBlank(message = "Geçmiş mesaj rolü boş olamaz.")
        @Pattern(regexp = "user|assistant", message = "Geçmiş mesaj rolü geçersiz.")
        String role,

        @NotBlank(message = "Geçmiş mesaj içeriği boş olamaz.")
        @Size(max = 8000, message = "Geçmiş mesaj çok uzun.")
        String content
) {
}
