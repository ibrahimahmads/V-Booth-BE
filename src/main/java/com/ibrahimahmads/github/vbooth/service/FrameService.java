package com.ibrahimahmads.github.vbooth.service;

import com.ibrahimahmads.github.vbooth.dto.request.BatchFrameRequest;
import com.ibrahimahmads.github.vbooth.dto.request.EditFrameRequest;
import com.ibrahimahmads.github.vbooth.dto.request.FrameRequest;
import com.ibrahimahmads.github.vbooth.dto.response.FrameResponse;
import com.ibrahimahmads.github.vbooth.entity.Frame;

import java.util.List;
import java.util.UUID;

public interface FrameService {
    FrameResponse saveFrame(FrameRequest payload);
    List<FrameResponse> getAllFrames();
    List<FrameResponse> getAllFramesByEventId(UUID eventId);
    List<FrameResponse> saveBatchFrames(BatchFrameRequest payload);
    FrameResponse updateFrame(UUID id, EditFrameRequest payload);
    Frame getFrameById(UUID id);
    FrameResponse getFrameResponseById(UUID id);
    void deleteFrame(UUID id);
}
