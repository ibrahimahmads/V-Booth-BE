package com.ibrahimahmads.github.vbooth.controller;

import com.ibrahimahmads.github.vbooth.dto.request.BatchFrameRequest;
import com.ibrahimahmads.github.vbooth.dto.request.EditFrameRequest;
import com.ibrahimahmads.github.vbooth.dto.request.FrameRequest;
import com.ibrahimahmads.github.vbooth.dto.response.FrameResponse;
import com.ibrahimahmads.github.vbooth.security.model.UserContext;
import com.ibrahimahmads.github.vbooth.service.FrameService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor
@RequestMapping("/api/v1/frames")
public class FrameController {
    private final FrameService frameService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<FrameResponse> save(@ModelAttribute FrameRequest payload, @AuthenticationPrincipal UserContext userContext) {
        return ResponseEntity.status(HttpStatus.CREATED).body(frameService.saveFrame(payload, userContext.getAccountId(), isAdmin(userContext)));
    }

    @PostMapping(value = "/batch", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<List<FrameResponse>> saveBatchFrame(@Valid @ModelAttribute BatchFrameRequest payload, @AuthenticationPrincipal UserContext userContext) {
        return ResponseEntity.status(HttpStatus.CREATED).body(frameService.saveBatchFrames(payload,userContext.getAccountId(),isAdmin(userContext)));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<FrameResponse>> getAllFrames() {
        return ResponseEntity.ok(frameService.getAllFrames());
    }

    @GetMapping(value = "/{id}")
    public ResponseEntity<FrameResponse> getFramesById(@PathVariable UUID id) {
        return ResponseEntity.ok(frameService.getFrameResponseById(id));
    }

    @GetMapping(value = "/event/{eventId}")
    public ResponseEntity<List<FrameResponse>> getFramesByEventId(@PathVariable UUID eventId) {
        return ResponseEntity.ok(frameService.getAllFramesByEventId(eventId));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<FrameResponse> update(@ModelAttribute EditFrameRequest payload, @PathVariable UUID id, @AuthenticationPrincipal UserContext userContext) {
        return ResponseEntity.ok(frameService.updateFrame(id, userContext.getAccountId(), payload, isAdmin(userContext)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id, @AuthenticationPrincipal UserContext userContext) {
        frameService.deleteFrame(id, userContext.getAccountId(), isAdmin(userContext));
        return ResponseEntity.noContent().build();
    }

    private static boolean isAdmin(UserContext user) {
        return user.getAuthorities().stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), "ROLE_ADMIN"));
    }
}
