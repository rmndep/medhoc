package com.assignmedoc.dto;

import com.assignmedoc.model.enums.TokenSource;
import com.assignmedoc.model.enums.TokenStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenResponse {
    private String tokenId;
    private String patientId;
    private String slotId;
    private String doctorId;
    private TokenSource source;
    private TokenStatus status;
    private Integer priorityScore;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String message;
}
