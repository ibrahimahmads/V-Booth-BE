package com.ibrahimahmads.github.vbooth.service.impl;

import com.ibrahimahmads.github.vbooth.dto.request.BatchFrameRequest;
import com.ibrahimahmads.github.vbooth.dto.request.FrameRequest;
import com.ibrahimahmads.github.vbooth.dto.response.FrameResponse;
import com.ibrahimahmads.github.vbooth.entity.Event;
import com.ibrahimahmads.github.vbooth.entity.Frame;
import com.ibrahimahmads.github.vbooth.repository.FrameRepository;
import com.ibrahimahmads.github.vbooth.service.CloudinaryService;
import com.ibrahimahmads.github.vbooth.service.EventService;
import com.ibrahimahmads.github.vbooth.service.FrameService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FrameServiceImpl implements FrameService {
    private final FrameRepository frameRepository;
    private final EventService eventService;
    private final CloudinaryService cloudinaryService;

    @Override
    public FrameResponse saveFrame(FrameRequest payload) {
        Event event = eventService.getEventById(payload.eventId());
        String overlay = cloudinaryService.uploadImageFrame(payload.overlay());
        Frame frame = Frame.builder()
                .event(event)
                .nameTheme(payload.nameTheme())
                .overlayUrl(overlay)
                .build();
        return frameRepository.save(frame).toResponse();
    }

    @Override
    @Transactional
    public List<FrameResponse> saveBatchFrames(BatchFrameRequest payload) {
        Event event = eventService.getEventById(payload.eventId());
        if(event.getNumberOfFrames() + payload.frames().size() > event.getPaket().getMaxFrame()){
            throw new IllegalArgumentException("Jumlah frame melebihi batas maksimum");
        }
        List<String> uploadedUrls = new ArrayList<>();
        try {
            List<Frame> frames = new ArrayList<>();

            for (BatchFrameRequest.FrameItem item : payload.frames()) {
                if (item.overlay().isEmpty()) {
                    throw new IllegalArgumentException(
                            "Overlay tidak boleh kosong untuk tema: " + item.nameTheme());
                }

                String overlayUrl = cloudinaryService.uploadImageFrame(item.overlay());
                uploadedUrls.add(overlayUrl);

                frames.add(Frame.builder()
                        .event(event)
                        .nameTheme(item.nameTheme())
                        .overlayUrl(overlayUrl)
                        .build());
            }

            return frameRepository.saveAll(frames).stream().map(Frame::toResponse).toList();
        } catch (Exception e) {
            // Rollback manual: hapus file Cloudinary yang sudah terlanjur terupload
            uploadedUrls.forEach(url -> {
                try {
                    cloudinaryService.deleteFile(url, "image");
                } catch (Exception ignored) {
                }
            });
            throw e;
        }
    }

    @Override
    public List<FrameResponse> getAllFrames() {
        return frameRepository.findAll().stream().map(Frame::toResponse).toList();
    }

    @Override
    public FrameResponse updateFrame(UUID id, FrameRequest payload) {
        if (payload.nameTheme().isBlank()) {
            throw new IllegalArgumentException("Nama tema tidak boleh kosong");
        }

        if (payload.overlay().isEmpty()) {
            throw new IllegalArgumentException("Overlay tidak boleh kosong");
        }

        Frame frame = frameRepository.findById(id).orElseThrow();
        cloudinaryService.deleteFile(frame.getOverlayUrl(), "image");
        String overlay = cloudinaryService.uploadImageFrame(payload.overlay());
        frame.setNameTheme(payload.nameTheme());
        frame.setOverlayUrl(overlay);
        return frameRepository.save(frame).toResponse();

    }

    @Override
    public void deleteFrame(UUID id) {
        Frame frame = frameRepository.findById(id).orElseThrow();
        cloudinaryService.deleteFile(frame.getOverlayUrl(), "image");
        frameRepository.delete(frame);
    }
}
