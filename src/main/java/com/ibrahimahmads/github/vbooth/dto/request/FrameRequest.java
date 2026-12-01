package com.ibrahimahmads.github.vbooth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public record FrameRequest(
        @NotBlank(message = "Id acara tidak boleh kosong!!!")
        UUID eventId,
        @NotBlank(message = "Tema tidak boleh kosong!!!")
        String nameTheme,
        @NotNull(message = "Overlay tidak boleh kosong!!!")
        MultipartFile overlay
) {
}
