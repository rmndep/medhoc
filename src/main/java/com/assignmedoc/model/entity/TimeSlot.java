package com.assignmedoc.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalTime;

@Entity
@Table(name = "time_slots", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"doctor_id", "start_time"})
})
@Getter
@Setter
@NoArgsConstructor
public class TimeSlot {
    @Id
    private String slotId;

    @Column(name = "doctor_id", nullable = false)
    private String doctorId;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(nullable = false)
    private Integer capacity;

    @Column(nullable = false)
    private Integer usedCapacity = 0;

    @Column(nullable = false)
    private Boolean isDelayed = false;

    @Column(nullable = false)
    private Integer delayMinutes = 0;

    @Version
    private Long version;

    public TimeSlot(String slotId, String doctorId, LocalTime startTime, LocalTime endTime, Integer capacity) {
        this.slotId = slotId;
        this.doctorId = doctorId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.capacity = capacity;
        this.usedCapacity = 0;
        this.isDelayed = false;
        this.delayMinutes = 0;
    }

    public Integer getAvailableCapacity() {
        return capacity - usedCapacity;
    }

    public Boolean isFull() {
        return usedCapacity >= capacity;
    }

    public void recordDelay(Integer minutes) {
        this.isDelayed = true;
        this.delayMinutes = minutes;
        // Optionally reduce capacity when delayed
        this.capacity = Math.max(1, capacity - (minutes / 15));
    }
}
