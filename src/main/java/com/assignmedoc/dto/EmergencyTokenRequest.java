package com.assignmedoc.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmergencyTokenRequest {
    private String patientId;
    private String doctorId;
    private String preferredSlot;
}
