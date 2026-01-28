package com.assignmedoc.repository;

import com.assignmedoc.model.entity.Token;
import com.assignmedoc.model.enums.TokenStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface TokenRepository extends JpaRepository<Token, String> {
    Optional<Token> findByTokenId(String tokenId);

    @Query("SELECT t FROM Token t WHERE t.slotId = :slotId AND t.status IN ('ACTIVE', 'WAITLISTED') ORDER BY t.priorityScore DESC, t.createdAt ASC")
    List<Token> findActiveTokensBySlot(String slotId);

    @Query("SELECT t FROM Token t WHERE t.slotId = :slotId AND t.status = :status")
    List<Token> findTokensBySlotAndStatus(String slotId, TokenStatus status);

    @Query("SELECT t FROM Token t WHERE t.patientId = :patientId AND t.status = 'ACTIVE'")
    List<Token> findActiveTokensByPatient(String patientId);

    @Query("SELECT COUNT(t) FROM Token t WHERE t.slotId = :slotId AND t.status = 'ACTIVE'")
    Integer countActiveTokensInSlot(String slotId);

    @Query("SELECT t FROM Token t WHERE t.slotId = :slotId AND t.status = 'WAITLISTED' ORDER BY t.priorityScore DESC, t.createdAt ASC")
    List<Token> findWaitlistedTokensBySlot(String slotId);
}
