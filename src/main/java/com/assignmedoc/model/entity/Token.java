package com.assignmedoc.model.entity;

import com.assignmedoc.model.enums.TokenSource;
import com.assignmedoc.model.enums.TokenStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tokens")
@Getter
@Setter
@NoArgsConstructor
public class Token {
    @Id
    private String tokenId;

    @Column(nullable = false)
    private String patientId;

    @Column(nullable = false)
    private String slotId;

    @Column(nullable = false)
    private String doctorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TokenSource source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TokenStatus status = TokenStatus.ACTIVE;

    @Column(nullable = false)
    private Integer priorityScore = 0;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Column
    private LocalDateTime completedAt;

    @Column
    private LocalDateTime cancelledAt;

    @Version
    private Long version;

    public Token(String tokenId, String patientId, String slotId, String doctorId, TokenSource source) {
        this.tokenId = tokenId;
        this.patientId = patientId;
        this.slotId = slotId;
        this.doctorId = doctorId;
        this.source = source;
        this.status = TokenStatus.ACTIVE;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.priorityScore = source.getWeight();
    }

    public void updatePriorityScore(Integer newScore) {
        this.priorityScore = newScore;
        this.updatedAt = LocalDateTime.now();
    }

    public void markCancelled() {
        this.status = TokenStatus.CANCELLED;
        this.cancelledAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void markNoShow() {
        this.status = TokenStatus.NO_SHOW;
        this.updatedAt = LocalDateTime.now();
    }

    public void markCompleted() {
        this.status = TokenStatus.COMPLETED;
        this.completedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void markWaitlisted() {
        this.status = TokenStatus.WAITLISTED;
        this.updatedAt = LocalDateTime.now();
    }
}
