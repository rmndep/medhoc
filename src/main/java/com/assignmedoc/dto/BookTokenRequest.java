package com.assignmedoc.dto;

import com.assignmedoc.model.enums.TokenSource;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BookTokenRequest {
    private String patientId;
    private String doctorId;
    private String preferredSlot;
    private TokenSource source;
}
