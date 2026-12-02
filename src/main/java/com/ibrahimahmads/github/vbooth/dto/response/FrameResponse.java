package com.ibrahimahmads.github.vbooth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class FrameResponse{
    private UUID id;
    private String nameTheme;
    private String overlayUrl;
    private UUID eventId;
}
