package com.stash.service;

import com.stash.model.Notification;
import com.stash.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class NotificationService {
    @Autowired
    private NotificationRepository notificationRepository;

    private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public List<Notification> getNotificationsForStash(Long stashId) {
        return notificationRepository.findAllByStashId(stashId);
    }

    public Notification createNotification(Notification notification) {
        Notification saved = notificationRepository.save(notification);
        broadcastNotification(notification.getStashId(), saved);
        return saved;
    }

    public SseEmitter registerEmitter(Long stashId) {
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        emitters.computeIfAbsent(stashId, k -> new ArrayList<>()).add(emitter);

        emitter.onCompletion(() -> removeEmitter(stashId, emitter));
        emitter.onTimeout(() -> removeEmitter(stashId, emitter));
        emitter.onError((e) -> removeEmitter(stashId, emitter));

        // Send a connection confirmation event
        try {
            emitter.send(SseEmitter.event().name("INIT")
                    .data("Połączono z powiadomieniami Smart Stash dla skrytki o numerze ID: " + stashId));
        } catch (IOException e) {
            removeEmitter(stashId, emitter);
        }

        return emitter;
    }

    private void removeEmitter(Long stashId, SseEmitter emitter) {
        List<SseEmitter> stashEmitters = emitters.get(stashId);
        if (stashEmitters != null) {
            stashEmitters.remove(emitter);
            if (stashEmitters.isEmpty()) {
                emitters.remove(stashId);
            }
        }
    }

    private void broadcastNotification(Long stashId, Notification notification) {
        List<SseEmitter> stashEmitters = emitters.get(stashId);
        if (stashEmitters == null || stashEmitters.isEmpty()) {
            return;
        }

        List<SseEmitter> deadEmitters = new ArrayList<>();
        for (SseEmitter emitter : new ArrayList<>(stashEmitters)) {
            try {
                emitter.send(SseEmitter.event()
                        .name("POWIADOMIENIE")
                        .id(String.valueOf(notification.getId()))
                        .data(notification));
            } catch (IOException | IllegalStateException e) {
                deadEmitters.add(emitter);
            }
        }

        for (SseEmitter dead : deadEmitters) {
            removeEmitter(stashId, dead);
        }
    }
}
