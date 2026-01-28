package com.assignmedoc.service;

import com.assignmedoc.model.entity.Doctor;
import com.assignmedoc.model.entity.TimeSlot;
import com.assignmedoc.repository.DoctorRepository;
import com.assignmedoc.repository.TimeSlotRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Service;
import java.time.LocalTime;

@Service
public class DataInitializationService implements CommandLineRunner {

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Override
    public void run(String... args) throws Exception {
        initializeDoctors();
        initializeTimeSlots();
    }

    private void initializeDoctors() {
        // Create 3 doctors
        Doctor doctor1 = new Doctor("D1", "Dr. Sharma", "Cardiology");
        Doctor doctor2 = new Doctor("D2", "Dr. Patel", "Orthopedics");
        Doctor doctor3 = new Doctor("D3", "Dr. Gupta", "Pediatrics");

        doctorRepository.save(doctor1);
        doctorRepository.save(doctor2);
        doctorRepository.save(doctor3);

        System.out.println("✓ 3 Doctors initialized");
    }

    private void initializeTimeSlots() {
        // Create time slots for each doctor
        // Doctor 1 - 3 slots
        createSlot("D1-09-10", "D1", LocalTime.of(9, 0), LocalTime.of(10, 0), 10);
        createSlot("D1-10-11", "D1", LocalTime.of(10, 0), LocalTime.of(11, 0), 10);
        createSlot("D1-14-15", "D1", LocalTime.of(14, 0), LocalTime.of(15, 0), 10);

        // Doctor 2 - 3 slots
        createSlot("D2-09-10", "D2", LocalTime.of(9, 0), LocalTime.of(10, 0), 8);
        createSlot("D2-10-11", "D2", LocalTime.of(10, 0), LocalTime.of(11, 0), 8);
        createSlot("D2-14-15", "D2", LocalTime.of(14, 0), LocalTime.of(15, 0), 8);

        // Doctor 3 - 3 slots
        createSlot("D3-09-10", "D3", LocalTime.of(9, 0), LocalTime.of(10, 0), 12);
        createSlot("D3-10-11", "D3", LocalTime.of(10, 0), LocalTime.of(11, 0), 12);
        createSlot("D3-14-15", "D3", LocalTime.of(14, 0), LocalTime.of(15, 0), 12);

        System.out.println("✓ 9 Time Slots initialized (3 doctors × 3 slots)");
    }

    private void createSlot(String slotId, String doctorId, LocalTime startTime, LocalTime endTime, Integer capacity) {
        TimeSlot slot = new TimeSlot(slotId, doctorId, startTime, endTime, capacity);
        timeSlotRepository.save(slot);
    }
}
