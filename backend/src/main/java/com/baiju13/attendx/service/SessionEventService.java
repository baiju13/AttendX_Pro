package com.baiju13.attendx.service;

import com.baiju13.attendx.dto.AttendanceRecordResponse;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Service
public class SessionEventService {

    private final Map<UUID, Set<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(UUID sessionId) {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.computeIfAbsent(sessionId, k -> new CopyOnWriteArraySet<>()).add(emitter);
        emitter.onCompletion(() -> remove(sessionId, emitter));
        emitter.onTimeout(() -> remove(sessionId, emitter));
        emitter.onError(e -> remove(sessionId, emitter));
        try {
            emitter.send(SseEmitter.event().name("connected").data("ok"));
        } catch (IOException e) {
            remove(sessionId, emitter);
        }
        return emitter;
    }

    public void publishRecord(UUID sessionId, AttendanceRecordResponse record) {
        afterCommit(() -> send(sessionId, "record", record));
    }

    public void publishEnded(UUID sessionId) {
        afterCommit(() -> {
            send(sessionId, "ended", "ended");
            Set<SseEmitter> set = emitters.remove(sessionId);
            if (set != null) set.forEach(SseEmitter::complete);
        });
    }

    @Scheduled(fixedRate = 25000)
    public void heartbeat() {
        emitters.forEach((sessionId, set) -> send(sessionId, "ping", "ping"));
    }

    private void send(UUID sessionId, String name, Object data) {
        Set<SseEmitter> set = emitters.get(sessionId);
        if (set == null) return;
        for (SseEmitter emitter : set) {
            try {
                emitter.send(SseEmitter.event().name(name).data(data));
            } catch (Exception e) {
                remove(sessionId, emitter);
            }
        }
    }

    private void remove(UUID sessionId, SseEmitter emitter) {
        Set<SseEmitter> set = emitters.get(sessionId);
        if (set != null) {
            set.remove(emitter);
            if (set.isEmpty()) emitters.remove(sessionId);
        }
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { action.run(); }
            });
        } else {
            action.run();
        }
    }
}
