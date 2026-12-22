package com.ibrahimahmads.github.vbooth.service.impl;

import com.ibrahimahmads.github.vbooth.dto.request.GreetingRequest;
import com.ibrahimahmads.github.vbooth.dto.request.GreetingUpdateRequest;
import com.ibrahimahmads.github.vbooth.dto.response.DownloadPhotoResponse;
import com.ibrahimahmads.github.vbooth.dto.response.GreetingsResponse;
import com.ibrahimahmads.github.vbooth.entity.Event;
import com.ibrahimahmads.github.vbooth.entity.Greetings;
import com.ibrahimahmads.github.vbooth.exception.custom.BusinessRuleException;
import com.ibrahimahmads.github.vbooth.exception.custom.DataNotFoundException;
import com.ibrahimahmads.github.vbooth.exception.custom.ForbiddenBussinessRuleException;
import com.ibrahimahmads.github.vbooth.repository.GreetingRepository;
import com.ibrahimahmads.github.vbooth.service.CloudinaryService;
import com.ibrahimahmads.github.vbooth.service.EventService;
import com.ibrahimahmads.github.vbooth.service.GreetingService;
import com.ibrahimahmads.github.vbooth.utils.enums.EventStatus;
import com.ibrahimahmads.github.vbooth.utils.helper.EditTokenUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GreetingServiceImpl implements GreetingService {
    private final GreetingRepository greetingRepository;
    private final CloudinaryService cloudinaryService;
    private final EventService eventService;
    private final TransactionTemplate tx;

    @Value("${vbooth.event-demo-name}")
    private String eventDemoName;

    @Override
    public GreetingsResponse save(GreetingRequest payload) {
        Event preview = eventService.getEventById(payload.eventId());
        validateEvent(preview);

        String photoUrl = cloudinaryService.uploadImage(payload.photo());
        String audioUrl;
        try {
            audioUrl = cloudinaryService.uploadAudio(payload.audio());
        } catch (RuntimeException e) {
            cloudinaryService.deleteFile(photoUrl, "image");
            throw e;
        }
        try {
            return tx.execute(status -> {
                String rawToken = EditTokenUtil.generate();
                Event event = eventService.getEventByIdForUpdate(payload.eventId());
                validateEvent(event); // cek ulang, data bisa berubah selama upload

                Greetings greeting = Greetings.builder()
                        .guestName(payload.guestName().trim())
                        .photoUrl(photoUrl)
                        .audioUrl(audioUrl)
                        .editTokenHash(EditTokenUtil.hash(rawToken))
                        .event(event)
                        .build();
                return greetingRepository.save(greeting).toResponse().toBuilder()
                        .editToken(rawToken)
                        .build();
            });
        } catch (RuntimeException e) {
            // Kuota penuh / gagal simpan: buang file yang sudah terunggah
            cloudinaryService.deleteFile(photoUrl, "image");
            cloudinaryService.deleteFile(audioUrl, "video");
            throw e;
        }
    }

    @Override
    public GreetingsResponse getResponseById(UUID id) {
        return getGreetingById(id).toResponse();
    }

    @Override
    public Greetings getGreetingById(UUID id) {
        return greetingRepository.findById(id).orElseThrow(() -> new DataNotFoundException("Greeting tidak ditemukan"));
    }

    @Override
    public Greetings getGreetingByIdAndEventAccountId(UUID id, UUID accountId) {
        return greetingRepository.findByIdAndEventAccountId(id, accountId).orElseThrow(()-> new DataNotFoundException("Greeting tidak ditemukan"));
    }

    @Override
    @Transactional
    public GreetingsResponse update(UUID id, String editToken,GreetingUpdateRequest payload) {
        Greetings greeting = getGreetingById(id);
        if(!EditTokenUtil.matches(editToken, greeting.getEditTokenHash())){
            throw new ForbiddenBussinessRuleException("Anda tidak memiliki izin untuk melakukan update");
        }

        if(greeting.getEvent().getEventName().equals(eventDemoName)){
            throw new BusinessRuleException("Event demo tidak dapat update ucapan");
        }

        String oldPhotoUrl = greeting.getPhotoUrl();
        String oldAudioUrl = greeting.getAudioUrl();
        String newPhotoUrl = null;
        String newAudioUrl = null;

        try {
            if (payload.hasPhoto()) {
                newPhotoUrl = cloudinaryService.uploadImage(payload.photo());
                greeting.setPhotoUrl(newPhotoUrl);
            }
            if (payload.hasAudio()) {
                newAudioUrl = cloudinaryService.uploadAudio(payload.audio());
                greeting.setAudioUrl(newAudioUrl);
            }
            greeting.setGuestName(payload.guestName().trim());
            greetingRepository.saveAndFlush(greeting);
        } catch (RuntimeException e) {
            // Gagal di tengah jalan: buang file baru yang sudah terlanjur terunggah
            if (newPhotoUrl != null) cloudinaryService.deleteFile(newPhotoUrl, "image");
            if (newAudioUrl != null) cloudinaryService.deleteFile(newAudioUrl, "video");
            throw e;
        }

        if (newPhotoUrl != null) cloudinaryService.deleteFile(oldPhotoUrl, "image");
        if (newAudioUrl != null) cloudinaryService.deleteFile(oldAudioUrl, "video");
        return greeting.toResponse();
    }

    @Override
    public List<GreetingsResponse> getAll() {
        return greetingRepository.findAll().stream().map(Greetings::toResponse).toList();
    }

    @Override
    public List<GreetingsResponse> getAllByEventId(UUID eventId) {
        return greetingRepository.findAllByEventId(eventId).stream().map(Greetings::toResponse).toList();
    }

    @Override
    @Transactional
    public void deleteById(UUID id, UUID accountId, Boolean isAdmin) {
        Greetings greetings = isAdmin? getGreetingById(id):getGreetingByIdAndEventAccountId(id,accountId);
        String photoUrl = greetings.getPhotoUrl();
        String audioUrl = greetings.getAudioUrl();
        greetingRepository.delete(greetings);
        greetingRepository.flush();
        cloudinaryService.deleteFile(photoUrl, "image");
        cloudinaryService.deleteFile(audioUrl, "video");
    }

    @Override
    public DownloadPhotoResponse downloadPhoto(UUID id) throws IOException {
        GreetingsResponse greeting = getResponseById(id);
        String hdCloudinaryUrl = greeting.getPhotoUrl().replace("/upload/", "/upload/q_100,f_png/");
        URL url = URI.create(hdCloudinaryUrl).toURL();
        InputStream inputStream = url.openStream();
        String fileName = "vbooth-greeting-" + greeting.getGuestName() + ".png";
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"");
        return DownloadPhotoResponse.builder()
                .inputStream(inputStream)
                .headers(headers)
                .build();
    }

    private void validateEvent(Event event) {
        if (event.getEventName().equals(eventDemoName)) {
            throw new BusinessRuleException("Event demo tidak dapat membuat ucapan");
        }
        if (event.getEventStatus() != EventStatus.ACTIVE) {
            throw new BusinessRuleException("Acara tidak aktif");
        }
        if (event.getNumberOfGreetings() + 1 > event.getPaket().getMaxGreetings()) {
            throw new BusinessRuleException("Jumlah ucapan melebihi batas maksimum");
        }
    }
}
