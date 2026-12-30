package com.ibrahimahmads.github.vbooth.service.impl;

import com.ibrahimahmads.github.vbooth.dto.request.EventCreateRequest;
import com.ibrahimahmads.github.vbooth.dto.request.EventUpdateRequest;
import com.ibrahimahmads.github.vbooth.dto.request.EventUserSeach;
import com.ibrahimahmads.github.vbooth.dto.response.EventResponse;
import com.ibrahimahmads.github.vbooth.entity.Account;
import com.ibrahimahmads.github.vbooth.entity.Event;
import com.ibrahimahmads.github.vbooth.exception.custom.BusinessRuleException;
import com.ibrahimahmads.github.vbooth.exception.custom.DataAlreadyExistException;
import com.ibrahimahmads.github.vbooth.exception.custom.DataNotFoundException;
import com.ibrahimahmads.github.vbooth.repository.EventRepository;
import com.ibrahimahmads.github.vbooth.service.AccountService;
import com.ibrahimahmads.github.vbooth.service.EventService;
import com.ibrahimahmads.github.vbooth.specification.EventAdminSpecification;
import com.ibrahimahmads.github.vbooth.specification.EventUserSpecification;
import com.ibrahimahmads.github.vbooth.utils.enums.EventStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventServiceImpl implements EventService {
    private final EventRepository eventRepository;
    private final AccountService accountService;

    @Value("${vbooth.event-demo-name}")
    private String eventDemoName;

    @Override
    public EventResponse save(UUID accountId, EventCreateRequest payload) {
        Account account = accountService.getAccountEntityById(accountId);

        if (payload.eventStartTime() != null && payload.eventEndTime() != null) {
            if (!payload.eventStartTime().isBefore(payload.eventEndTime())) {
                throw new BusinessRuleException("Waktu mulai acara harus lebih awal dari waktu selesai");
            }
        }

        if (eventRepository.existsBySlug(payload.slug().toLowerCase().trim())) {
            throw new DataAlreadyExistException("Slug atau link event sudah digunakan, silakan pilih link lain");
        }

        Event event = Event.builder()
                .eventName(payload.eventName())
                .eventDescription(payload.eventDescription())
                .eventDate(payload.eventDate())
                .eventStartTime(payload.eventStartTime())
                .eventEndTime(payload.eventEndTime())
                .eventLocation(payload.eventLocation())
                .account(account)
                .slug(payload.slug().toLowerCase().trim())
                .eventStatus(EventStatus.DRAFT)
                .build();
        return eventRepository.save(event).toResponse();
    }

    @Override
    public EventResponse save(Event event) {
        return eventRepository.save(event).toResponse();
    }

    @Override
    public EventResponse getEventMeById(UUID id, UUID accountId) {
        Event event = eventRepository.findByIdAndAccount_Id(id,accountId).orElseThrow(()-> new DataNotFoundException("Event tidak ditemukan"));
        return event.toResponse();
    }

    @Override
    public EventResponse getEventResponseById(UUID id) {
        return getEventById(id).toResponse();
    }

    @Override
    public Event getEventById(UUID id) {
        return eventRepository.findByid(id).orElseThrow(()-> new DataNotFoundException("Event tidak ditemukan"));
    }

    @Override
    @Transactional
    public EventResponse update(UUID accountId, UUID id, EventUpdateRequest payload) {
        Event event = eventRepository.findByIdAndAccount_Id(id,accountId).orElseThrow(()-> new DataNotFoundException("Event tidak ditemukan"));
        boolean isEventNameDemo = payload.eventName().equalsIgnoreCase(eventDemoName);

        if(isEventNameDemo){
            throw new BusinessRuleException("Nama event tidak boleh sama dengan nama 'demo'");
        }

        if (event.getEventStatus() == EventStatus.COMPLETED || event.getEventStatus() == EventStatus.ARCHIVED || event.getEventStatus() == EventStatus.CANCELLED) {
            throw new BusinessRuleException("Event yang sudah selesai atau dibatalkan tidak dapat diubah");
        }

        LocalDate currentDate = event.getEventDate();

        boolean isWithin48Hours = currentDate != null && currentDate.isBefore(LocalDate.now().plusDays(2));

        boolean isDateChanged = currentDate != null && !currentDate.isEqual(payload.eventDate());
        boolean isTimeChanged = (payload.eventStartTime() != null && !payload.eventStartTime().equals(event.getEventStartTime())) ||
                (payload.eventEndTime() != null && !payload.eventEndTime().equals(event.getEventEndTime()));

        if (isWithin48Hours && (isDateChanged || isTimeChanged)) {
            throw new BusinessRuleException("Event tidak dapat diubah saat H-2 atau pada hari acara berlangsung");
        }

        if (payload.eventStartTime() != null && payload.eventEndTime() != null) {
            if (!payload.eventStartTime().isBefore(payload.eventEndTime())) {
                throw new BusinessRuleException("Waktu mulai acara harus lebih awal dari waktu selesai");
            }
        }

        String newSlug = payload.slug().toLowerCase().trim();
        boolean isEventSlugDemo = newSlug.equalsIgnoreCase(eventDemoName);
        String currentSlug = event.getSlug();
        if (currentSlug == null || !currentSlug.equalsIgnoreCase(newSlug)) {
            if (isWithin48Hours) {
                throw new BusinessRuleException("Link event tidak dapat diubah saat mendekati hari H");
            }

            if (isEventSlugDemo) {
                throw new BusinessRuleException("Slug atau link event tidak boleh sama dengan nama demo");
            }

            if (eventRepository.existsBySlug(newSlug)) {
                throw new DataAlreadyExistException("Slug atau link event sudah digunakan, silakan pilih link lain");
            }
            event.setSlug(newSlug);
        }

        event.setEventName(payload.eventName());
        event.setEventDescription(payload.eventDescription());
        event.setEventDate(payload.eventDate());
        event.setEventTypes(payload.eventType());
        event.setEventStartTime(payload.eventStartTime());
        event.setEventEndTime(payload.eventEndTime());
        event.setEventLocation(payload.eventLocation());
        eventStatusRefresh(event);
        Event updatedEvent = eventRepository.save(event);
        return updatedEvent.toResponse();
    }

    @Override
    public void delete(UUID id, UUID accountId) {
        Event event = eventRepository.findByIdAndAccount_Id(id,accountId).orElseThrow(()-> new DataNotFoundException("Event tidak ditemukan"));
        List<EventStatus> deletableStatuses = List.of(
                EventStatus.DRAFT,
                EventStatus.CANCELLED
        );

        if (!deletableStatuses.contains(event.getEventStatus())) {
            throw new BusinessRuleException("Event yang sudah aktif atau selesai tidak dapat dihapus. Anda hanya dapat mengarsipkannya.");
        }
        eventRepository.delete(event);
    }

    @Override
    public Page<EventResponse> getAll(Pageable pageable, EventUserSeach search) {
        Specification<Event> specification = EventAdminSpecification.getSpecification(search);
        return eventRepository.findAll(specification,pageable).map(Event::toResponse);
    }

    @Override
    public Page<EventResponse> getAllByAccountId(UUID accountId, Pageable pageable, EventUserSeach search) {
        Specification<Event> specification = EventUserSpecification.getSpecification(accountId, search);
        return eventRepository.findAll(specification, pageable).map(Event::toResponse);
    }

    @Override
    public void eventStatusRefresh(Event event) {
        if (event.getEventName().equals(eventDemoName)) return;
        if (event.getEventStatus() == EventStatus.COMPLETED || event.getEventStatus() == EventStatus.CANCELLED
        || event.getEventStatus() == EventStatus.ARCHIVED) {
            return;
        }

        boolean hasSlug = event.getSlug() != null && !event.getSlug().isBlank();
        boolean hasFrame = event.getNumberOfFrames() > 0;
        boolean hasEventDate = event.getEventDate() != null;

        event.setEventStatus(hasSlug && hasFrame && hasEventDate? EventStatus.ACTIVE : EventStatus.DRAFT);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EventResponse> getEventBySlug(String slug) {
        return eventRepository.findBySlug(slug).filter(e->e.getEventStatus() != EventStatus.ARCHIVED).map(Event::toResponse);
    }

    @Override
    @Transactional
    public int completeEvent(LocalDate cutOff) {
        return eventRepository.completedEventStatus(EventStatus.ACTIVE, EventStatus.COMPLETED,cutOff);
    }

    @Override
    @Transactional
    public int archivedExpiredEvent(LocalDate today) {
        List<Event> completedEventListToday = eventRepository.findAllByEventStatusAndEventDateBefore(EventStatus.COMPLETED,today);
        int archived = 0;
        for (Event event : completedEventListToday) {
            if(event.getPaket() == null) continue;
            Integer period = event.getPaket().getGaleryActivePeriod();
            if(period == null) continue;
            if(event.getEventDate().plusDays(period).isBefore(today)){
                event.setEventStatus(EventStatus.ARCHIVED);
                archived++;
            }
        }
        return archived;
    }

    @Override
    public Boolean isEventNameExist(String eventName) {
        return eventRepository.existsByEventName(eventName);
    }

    @Override
    public Event getEventByIdForUpdate(UUID id) {
        return eventRepository.findByIdForUpdate(id).orElseThrow(()-> new DataNotFoundException("Event tidak ditemukan"));
    }
}
