package com.ibrahimahmads.github.vbooth.dto.request;

import jakarta.validation.constraints.NotBlank;
import org.springframework.web.multipart.MultipartFile;

public record EditFrameRequest(
        @NotBlank(message = "Tema tidak boleh kosong!!!")
        String nameTheme,
        MultipartFile overlay
) {
}
