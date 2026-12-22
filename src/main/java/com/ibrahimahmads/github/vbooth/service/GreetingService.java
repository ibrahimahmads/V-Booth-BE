package com.ibrahimahmads.github.vbooth.service;

import com.ibrahimahmads.github.vbooth.dto.request.GreetingRequest;
import com.ibrahimahmads.github.vbooth.dto.request.GreetingUpdateRequest;
import com.ibrahimahmads.github.vbooth.dto.response.DownloadPhotoResponse;
import com.ibrahimahmads.github.vbooth.dto.response.GreetingsResponse;
import com.ibrahimahmads.github.vbooth.entity.Greetings;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

public interface GreetingService {
    GreetingsResponse save(GreetingRequest greetings);
    GreetingsResponse getResponseById(UUID id);
    Greetings getGreetingById(UUID id);
    Greetings getGreetingByIdAndEventAccountId(UUID id,UUID accountId);
    GreetingsResponse update(UUID id, String editToken,GreetingUpdateRequest greetings);
    List<GreetingsResponse> getAll();
    void deleteById(UUID id, UUID accountId, Boolean isAdmin);
    DownloadPhotoResponse downloadPhoto(UUID id) throws IOException;
    List<GreetingsResponse> getAllByEventId(UUID eventId);
}
