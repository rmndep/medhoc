package com.assignmedoc.simulation;

import com.assignmedoc.model.entity.Doctor;
import com.assignmedoc.model.entity.TimeSlot;
import com.assignmedoc.model.entity.Token;
import com.assignmedoc.model.enums.TokenSource;
import com.assignmedoc.repository.DoctorRepository;
import com.assignmedoc.repository.TimeSlotRepository;
import com.assignmedoc.repository.TokenRepository;
import com.assignmedoc.service.TokenAllocationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * One-day simulation demonstrating:
 * - Normal token allocation
 * - Reallocation when slot is full
 * - Emergency insertion with cascading shifts
 * - Cancellations and no-shows with auto-promotion
 * - Doctor delays with capacity reduction
 */
@Component
public class OneDaySimulation implements CommandLineRunner {

    @Autowired
    private TokenAllocationService tokenAllocationService;

    @Autowired
    private TokenRepository tokenRepository;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Override
    public void run(String... args) throws Exception {
        // Uncomment to enable simulation
        // runSimulation();
    }

    public void runSimulation() throws Exception {
        System.out.println("\n" + "=".repeat(80));
        System.out.println("  ONE-DAY SIMULATION: 3 DOCTORS, DYNAMIC REBALANCING");
        System.out.println("=".repeat(80) + "\n");

        // ============ MORNING: ONLINE BOOKINGS ============
        System.out.println("┌─ 09:00 AM: ONLINE BOOKINGS ARRIVE");
        System.out.println("└─ Dr. Sharma's slot D1-09-10 (capacity: 10)");
        
        for (int i = 1; i <= 8; i++) {
            Token token = tokenAllocationService.allocateToken(
                "P" + (100 + i),
                "D1",
                "D1-09-10",
                TokenSource.ONLINE
            );
            System.out.println("  ✓ Patient P" + (100 + i) + " → Token " + token.getTokenId() 
                + " (status: " + token.getStatus() + ", priority: " + token.getPriorityScore() + ")");
        }

        // Check slot status
        TimeSlot slot1 = timeSlotRepository.findBySlotId("D1-09-10").get();
        System.out.println("  📊 D1-09-10: " + slot1.getUsedCapacity() + "/" + slot1.getCapacity() + "\n");

        // ============ MID-MORNING: PAID PATIENT (HIGHER PRIORITY) ============
        System.out.println("┌─ 09:45 AM: PAID PATIENT ARRIVES (Higher Priority)");
        System.out.println("└─ Slot D1-09-10 at 8/10 capacity");

        Token paidToken = tokenAllocationService.allocateToken(
            "P201",
            "D1",
            "D1-09-10",
            TokenSource.PAID
        );
        System.out.println("  ✓ Patient P201 (PAID) → Token " + paidToken.getTokenId() 
            + " (status: " + paidToken.getStatus() + ", priority: " + paidToken.getPriorityScore() + ")");

        slot1 = timeSlotRepository.findBySlotId("D1-09-10").get();
        System.out.println("  📊 D1-09-10: " + slot1.getUsedCapacity() + "/" + slot1.getCapacity() + "\n");

        // ============ FILL SLOT COMPLETELY ============
        System.out.println("┌─ 10:00 AM: SLOT BECOMES FULL (9/10)");
        System.out.println("└─ One more ONLINE booking → triggers reallocation");

        Token walkinToken = tokenAllocationService.allocateToken(
            "P301",
            "D1",
            "D1-09-10",
            TokenSource.WALK_IN
        );
        System.out.println("  ✓ Patient P301 (WALK_IN) → Token " + walkinToken.getTokenId() 
            + " (status: " + walkinToken.getStatus() + ", priority: " + walkinToken.getPriorityScore() + ")");

        slot1 = timeSlotRepository.findBySlotId("D1-09-10").get();
        System.out.println("  📊 D1-09-10: " + slot1.getUsedCapacity() + "/" + slot1.getCapacity() + "\n");

        // ============ EMERGENCY PATIENT ============
        System.out.println("┌─ 10:15 AM: EMERGENCY PATIENT ARRIVES 🚑");
        System.out.println("└─ Slot D1-10-11 (attempting insertion)");

        TimeSlot slot2 = timeSlotRepository.findBySlotId("D1-10-11").get();
        System.out.println("  Before: D1-10-11 capacity " + slot2.getUsedCapacity() + "/" + slot2.getCapacity());

        Token emergencyToken = tokenAllocationService.emergencyInsert(
            "P999",
            "D1",
            "D1-10-11"
        );
        System.out.println("  ✓ Patient P999 (EMERGENCY) → Token " + emergencyToken.getTokenId() 
            + " (status: " + emergencyToken.getStatus() + ", priority: " + emergencyToken.getPriorityScore() + ")");

        slot2 = timeSlotRepository.findBySlotId("D1-10-11").get();
        System.out.println("  After: D1-10-11 capacity " + slot2.getUsedCapacity() + "/" + slot2.getCapacity() + "\n");

        // ============ CANCELLATION WITH AUTO-PROMOTION ============
        System.out.println("┌─ 10:30 AM: PATIENT CANCELLATION (P101)");
        System.out.println("└─ Auto-promotion from waitlist (if any)");

        long waitlistedBefore = tokenRepository.findWaitlistedTokensBySlot("D1-09-10").size();
        tokenAllocationService.handleCancellation(paidToken.getTokenId());
        long waitlistedAfter = tokenRepository.findWaitlistedTokensBySlot("D1-09-10").size();

        System.out.println("  ✓ Token " + paidToken.getTokenId() + " cancelled");
        System.out.println("  📊 Waitlist before: " + waitlistedBefore + ", After: " + waitlistedAfter + "\n");

        // ============ NO-SHOW ============
        System.out.println("┌─ 10:45 AM: NO-SHOW (Patient P102)");
        System.out.println("└─ Marked as NO_SHOW, capacity freed");

        // Get a token to mark as no-show
        Token noShowToken = tokenRepository.findActiveTokensBySlot("D1-09-10").stream()
            .filter(t -> t.getPatientId().equals("P102"))
            .findFirst()
            .orElse(null);

        if (noShowToken != null) {
            tokenAllocationService.handleNoShow(noShowToken.getTokenId());
            System.out.println("  ✓ Token " + noShowToken.getTokenId() + " marked as NO_SHOW");
            slot1 = timeSlotRepository.findBySlotId("D1-09-10").get();
            System.out.println("  📊 D1-09-10: " + slot1.getUsedCapacity() + "/" + slot1.getCapacity() + "\n");
        }

        // ============ DOCTOR DELAY ============
        System.out.println("┌─ 11:00 AM: DOCTOR DELAYED (20 minutes)");
        System.out.println("└─ Capacity temporarily reduced, excess tokens rebalanced");

        TimeSlot slotBefore = timeSlotRepository.findBySlotId("D1-09-10").get();
        int capacityBefore = slotBefore.getCapacity();
        tokenAllocationService.recordDoctorDelay("D1-09-10", 20);
        TimeSlot slotAfter = timeSlotRepository.findBySlotId("D1-09-10").get();
        int capacityAfter = slotAfter.getCapacity();

        System.out.println("  ✓ Delay recorded: 20 minutes");
        System.out.println("  📊 Capacity before: " + capacityBefore + ", after: " + capacityAfter 
            + ", used: " + slotAfter.getUsedCapacity() + "\n");

        // ============ FINAL STATUS ============
        System.out.println("┌─ 11:30 AM: FINAL SLOT STATUS");
        System.out.println("└─ All 3 doctors");

        for (String doctorId : new String[]{"D1", "D2", "D3"}) {
            System.out.println("\n  Dr. " + doctorRepository.findById(doctorId).get().getName());
            for (TimeSlot s : timeSlotRepository.findByDoctorId(doctorId)) {
                long activeCount = tokenRepository.countActiveTokensInSlot(s.getSlotId());
                long waitlistedCount = tokenRepository.findWaitlistedTokensBySlot(s.getSlotId()).size();
                System.out.println("    " + s.getSlotId() + ": " + s.getUsedCapacity() + "/" + s.getCapacity() 
                    + " active, " + waitlistedCount + " waitlisted");
            }
        }

        System.out.println("\n" + "=".repeat(80));
        System.out.println("  SIMULATION COMPLETE ✓");
        System.out.println("=".repeat(80) + "\n");
    }
}
