package com.baiju13.attendx.service;

import com.baiju13.attendx.domain.AuditLog;
import com.baiju13.attendx.domain.User;
import com.baiju13.attendx.dto.AuditLogResponse;
import com.baiju13.attendx.repository.AuditLogRepository;
import com.baiju13.attendx.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditService(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void log(UUID actorId, String action, String entity, UUID entityId, String details) {
        User actor = actorId == null ? null : userRepository.getReferenceById(actorId);
        auditLogRepository.save(new AuditLog(actor, action, entity, entityId, details));
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> listRecent() {
        return auditLogRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(log -> new AuditLogResponse(
                        log.getId(),
                        log.getActor() == null ? null : log.getActor().getId(),
                        log.getActor() == null ? null : log.getActor().getEmail(),
                        log.getAction(), log.getEntity(), log.getEntityId(),
                        log.getDetails(), log.getCreatedAt()))
                .toList();
    }
}
