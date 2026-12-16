package com.ibrahimahmads.github.vbooth.dto.request;

import jakarta.validation.constraints.NotBlank;
import org.springframework.web.multipart.MultipartFile;

public record GreetingUpdateRequest(
        @NotBlank(message = "Nama tamu tidak boleh kosong!!!")
        String guestName,
        MultipartFile photo,
        MultipartFile audio
) {
    public boolean hasPhoto() { return photo != null && !photo.isEmpty(); }
    public boolean hasAudio() { return audio != null && !audio.isEmpty(); }
}
