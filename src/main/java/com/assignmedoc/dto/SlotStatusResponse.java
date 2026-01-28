package com.assignmedoc.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SlotStatusResponse {
    private String slotId;
    private String doctorId;
    private Integer capacity;
    private Integer used;
    private Integer available;
    private Boolean isFull;
    private Object tokens;
}
