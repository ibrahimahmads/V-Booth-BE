package com.ibrahimahmads.github.vbooth.controller;

import com.ibrahimahmads.github.vbooth.dto.request.GreetingRequest;
import com.ibrahimahmads.github.vbooth.dto.request.GreetingUpdateRequest;
import com.ibrahimahmads.github.vbooth.dto.response.DownloadPhotoResponse;
import com.ibrahimahmads.github.vbooth.dto.response.GreetingsResponse;
import com.ibrahimahmads.github.vbooth.security.model.UserContext;
import com.ibrahimahmads.github.vbooth.service.GreetingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/greetings")
@RequiredArgsConstructor
public class GreetingController {
    private final GreetingService greetingService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<GreetingsResponse> save(@Valid @ModelAttribute GreetingRequest payload) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(greetingService.save(payload));
    }

    @GetMapping(value = "/event/{eventId}")
    public ResponseEntity<List<GreetingsResponse>> showAllGreetingsByEventId(@PathVariable UUID eventId) {
        return ResponseEntity.ok(greetingService.getAllByEventId(eventId));
    }

    @GetMapping(value = "/{id}")
    public ResponseEntity<GreetingsResponse> showGreetingById(@PathVariable UUID id) {
        return ResponseEntity.ok(greetingService.getResponseById(id));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<GreetingsResponse>> showAllGreetings() {
        return ResponseEntity.ok(greetingService.getAll());
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<GreetingsResponse> update(
            @PathVariable UUID id,
            @RequestHeader(value = "X-Edit-Token", required = false) String editToken,
            @Valid @ModelAttribute GreetingUpdateRequest payload) {

        GreetingsResponse response = greetingService.update(id, editToken,payload);

        return ResponseEntity.ok(response);
    }

    @DeleteMapping(value = "/{id}")
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id,@AuthenticationPrincipal UserContext userContext) {
        Boolean isAdmin = userContext.getAuthorities().stream().anyMatch(role -> Objects.equals(role.getAuthority(), "ROLE_ADMIN"));
        greetingService.deleteById(id,userContext.getAccountId(),isAdmin);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<InputStreamResource> downloadHDPhoto(@PathVariable UUID id) {
        try {
            DownloadPhotoResponse response = greetingService.downloadPhoto(id);
            return ResponseEntity.ok()
                    .headers(response.getHeaders())
                    .contentType(MediaType.IMAGE_PNG)
                    .body(new InputStreamResource(response.getInputStream()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
