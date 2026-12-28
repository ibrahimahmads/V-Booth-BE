package com.ibrahimahmads.github.vbooth.service.impl;

import com.ibrahimahmads.github.vbooth.dto.request.BatchFrameRequest;
import com.ibrahimahmads.github.vbooth.dto.request.EditFrameRequest;
import com.ibrahimahmads.github.vbooth.dto.request.FrameRequest;
import com.ibrahimahmads.github.vbooth.dto.response.FrameResponse;
import com.ibrahimahmads.github.vbooth.entity.Event;
import com.ibrahimahmads.github.vbooth.entity.Frame;
import com.ibrahimahmads.github.vbooth.exception.custom.BusinessRuleException;
import com.ibrahimahmads.github.vbooth.exception.custom.DataNotFoundException;
import com.ibrahimahmads.github.vbooth.exception.custom.ForbiddenBussinessRuleException;
import com.ibrahimahmads.github.vbooth.repository.FrameRepository;
import com.ibrahimahmads.github.vbooth.service.CloudinaryService;
import com.ibrahimahmads.github.vbooth.service.EventService;
import com.ibrahimahmads.github.vbooth.service.FrameService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class FrameServiceImpl implements FrameService {
    private final FrameRepository frameRepository;
    private final EventService eventService;
    private final CloudinaryService cloudinaryService;

    @Override
    @Transactional
    public FrameResponse saveFrame(FrameRequest payload, UUID accountId, boolean isAdmin) {
        Event event = eventService.getEventById(payload.eventId());
        assertCanManage(event, accountId, isAdmin);
        if(event.getNumberOfFrames() + 1 > event.getPaket().getMaxFrame()){
            throw new BusinessRuleException("Jumlah frame melebihi batas maksimum");
        }
        String overlay = cloudinaryService.uploadImageFrame(payload.overlay());
        try {
            Frame frame = Frame.builder()
                    .event(event)
                    .nameTheme(payload.nameTheme())
                    .overlayUrl(overlay)
                    .build();
            Frame saved = frameRepository.saveAndFlush(frame);
            eventService.eventStatusRefresh(event);
            return saved.toResponse();
        } catch (Exception e) {
            try { deleteQuietly(overlay); } catch (Exception ignored) {}
            throw e;
        }
    }

    @Override
    @Transactional
    public List<FrameResponse> saveBatchFrames(BatchFrameRequest payload, boolean isAdmin) {
        Event event = eventService.getEventById(payload.eventId());
        assertCanManage(event, event.getAccount().getId(), isAdmin);
        if(event.getNumberOfFrames() + payload.frames().size() > event.getPaket().getMaxFrame()){
            throw new BusinessRuleException("Jumlah frame melebihi batas maksimum");
        }
        List<String> uploadedUrls = new ArrayList<>();
        try {
            List<Frame> frames = new ArrayList<>();

            for (BatchFrameRequest.FrameItem item : payload.frames()) {
                if (item.overlay().isEmpty()) {
                    throw new BusinessRuleException(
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
            eventService.eventStatusRefresh(event);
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
    public List<FrameResponse> getAllFramesByEventId(UUID eventId) {
        return frameRepository.findAllByEventId(eventId).stream().map(Frame::toResponse).toList();
    }

    @Override
    public Frame getFrameById(UUID id) {
        return frameRepository.findById(id).orElseThrow(()-> new DataNotFoundException("Frame tidak ditemukan"));
    }

    @Override
    public FrameResponse getFrameResponseById(UUID id) {
        return getFrameById(id).toResponse();
    }

    @Override
    @Transactional
    public FrameResponse updateFrame(UUID id,UUID accountId, EditFrameRequest payload, boolean isAdmin) {
        Frame frame = getFrameById(id);
        assertCanManage(frame.getEvent(), accountId, isAdmin);
        frame.setNameTheme(payload.nameTheme());
        if(payload.overlay() == null || payload.overlay().isEmpty()){
            return frameRepository.save(frame).toResponse();
        }
        String currentOverlayUrl = frame.getOverlayUrl();
        String overlay = cloudinaryService.uploadImageFrame(payload.overlay());
        frame.setOverlayUrl(overlay);
        Frame saved;
        try {
            saved = frameRepository.saveAndFlush(frame);
        } catch (Exception e) {
            deleteQuietly(overlay);   // DB gagal: buang file baru
            throw e;
        }

        deleteQuietly(currentOverlayUrl);       // sukses: buang file lama, kegagalan cukup di-log
        return saved.toResponse();
    }

    @Override
    @Transactional
    public void deleteFrame(UUID id, UUID accountId, boolean isAdmin) {
        Frame frame = getFrameById(id);
        assertCanManage(frame.getEvent(), accountId, isAdmin);
        String overlayUrl = frame.getOverlayUrl();
        frameRepository.delete(frame);
        frameRepository.flush();
        deleteQuietly(overlayUrl);
    }

    private void assertCanManage(Event event, UUID accountId, boolean isAdmin) {
        if (isAdmin) return;
        if (event.getAccount() == null || !event.getAccount().getId().equals(accountId)) {
            throw new ForbiddenBussinessRuleException("Anda tidak memiliki izin untuk melakukan ini");
        }
    }

    private void deleteQuietly(String url) {
        try {
            cloudinaryService.deleteFile(url, "image");
        } catch (Exception e) {
            log.warn("Gagal menghapus file Cloudinary: {}", url, e);
        }
    }
}
