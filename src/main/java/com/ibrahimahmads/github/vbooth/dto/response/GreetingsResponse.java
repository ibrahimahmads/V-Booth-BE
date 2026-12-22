package com.ibrahimahmads.github.vbooth.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Builder(toBuilder = true)
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GreetingsResponse {
    private UUID id;
    private String editToken;
    private String guestName;
    private String photoUrl;
    private String audioUrl;
    private String tgl;
    private String jam;
}
