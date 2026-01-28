package com.assignmedoc.repository;

import com.assignmedoc.model.entity.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

@Repository
public interface TimeSlotRepository extends JpaRepository<TimeSlot, String> {
    List<TimeSlot> findByDoctorId(String doctorId);

    @Lock(LockModeType.OPTIMISTIC)
    Optional<TimeSlot> findBySlotId(String slotId);

    @Query("SELECT t FROM TimeSlot t WHERE t.doctorId = :doctorId ORDER BY t.startTime ASC")
    List<TimeSlot> findSlotsByDoctorOrderedByTime(String doctorId);
}
