package com.baiju13.attendx.repository;

import com.baiju13.attendx.domain.UsedQrNonce;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UsedQrNonceRepository extends JpaRepository<UsedQrNonce, UUID> {
    boolean existsBySessionIdAndStudentIdAndNonce(UUID sessionId, UUID studentId, String nonce);
}
