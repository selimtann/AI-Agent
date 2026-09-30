package com.selim.agent.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ChatRequest(
        @NotBlank(message = "Mesaj boş bırakılamaz.")
        @Size(max = 4000, message = "Mesaj en fazla 4000 karakter olabilir.")
        String message,

        @Valid
        @Size(max = 12, message = "En fazla 12 geçmiş mesaj gönderilebilir.")
        List<HistoryMessage> history
) {
    public ChatRequest {
        history = history == null ? List.of() : List.copyOf(history);
    }
}
