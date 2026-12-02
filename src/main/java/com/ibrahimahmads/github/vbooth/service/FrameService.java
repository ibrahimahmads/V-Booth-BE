package com.ibrahimahmads.github.vbooth.service;

import com.ibrahimahmads.github.vbooth.dto.request.BatchFrameRequest;
import com.ibrahimahmads.github.vbooth.dto.request.FrameRequest;
import com.ibrahimahmads.github.vbooth.dto.response.FrameResponse;
import com.ibrahimahmads.github.vbooth.entity.Frame;

import java.util.List;
import java.util.UUID;

public interface FrameService {
    FrameResponse saveFrame(FrameRequest payload);
    List<FrameResponse> getAllFrames();
    List<FrameResponse> saveBatchFrames(BatchFrameRequest payload);
    FrameResponse updateFrame(UUID id,FrameRequest payload);
    void deleteFrame(UUID id);
}
