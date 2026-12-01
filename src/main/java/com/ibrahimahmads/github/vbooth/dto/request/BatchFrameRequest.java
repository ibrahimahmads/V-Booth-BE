package com.ibrahimahmads.github.vbooth.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public record BatchFrameRequest(
        @NotNull(message = "Id acara tidak boleh kosong!!!")
        UUID eventId,

        @NotEmpty(message = "Daftar frame tidak boleh kosong!!!")
        @Valid
        List<FrameItem> frames
) {
    public record FrameItem(
            @NotBlank(message = "Tema tidak boleh kosong!!!")
            String nameTheme,
            @NotNull(message = "Overlay tidak boleh kosong!!!")
            MultipartFile overlay
    ) {
    }
}
