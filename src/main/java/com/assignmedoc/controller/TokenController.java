package com.assignmedoc.controller;

import com.assignmedoc.dto.BookTokenRequest;
import com.assignmedoc.dto.EmergencyTokenRequest;
import com.assignmedoc.dto.SlotStatusResponse;
import com.assignmedoc.dto.TokenResponse;
import com.assignmedoc.model.entity.TimeSlot;
import com.assignmedoc.model.entity.Token;
import com.assignmedoc.repository.TimeSlotRepository;
import com.assignmedoc.repository.TokenRepository;
import com.assignmedoc.service.TokenAllocationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class TokenController {

    @Autowired
    private TokenAllocationService tokenAllocationService;

    @Autowired
    private TokenRepository tokenRepository;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @PostMapping("/tokens")
    public ResponseEntity<TokenResponse> bookToken(@RequestBody BookTokenRequest request) {
        try {
            Token token = tokenAllocationService.allocateToken(
                request.getPatientId(),
                request.getDoctorId(),
                request.getPreferredSlot(),
                request.getSource()
            );

            TokenResponse response = new TokenResponse();
            response.setTokenId(token.getTokenId());
            response.setPatientId(token.getPatientId());
            response.setSlotId(token.getSlotId());
            response.setDoctorId(token.getDoctorId());
            response.setSource(token.getSource());
            response.setStatus(token.getStatus());
            response.setPriorityScore(token.getPriorityScore());
            response.setCreatedAt(token.getCreatedAt());
            response.setUpdatedAt(token.getUpdatedAt());
            response.setMessage("Token booked successfully. Status: " + token.getStatus());

            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            TokenResponse error = new TokenResponse();
            error.setMessage("Error booking token: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    @PostMapping("/tokens/{tokenId}/cancel")
    public ResponseEntity<TokenResponse> cancelToken(@PathVariable String tokenId) {
        try {
            tokenAllocationService.handleCancellation(tokenId);
            Token token = tokenRepository.findByTokenId(tokenId).get();

            TokenResponse response = new TokenResponse();
            response.setTokenId(token.getTokenId());
            response.setPatientId(token.getPatientId());
            response.setSlotId(token.getSlotId());
            response.setStatus(token.getStatus());
            response.setMessage("Token cancelled successfully");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            TokenResponse error = new TokenResponse();
            error.setMessage("Error cancelling token: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    @PostMapping("/tokens/{tokenId}/no-show")
    public ResponseEntity<TokenResponse> markNoShow(@PathVariable String tokenId) {
        try {
            tokenAllocationService.handleNoShow(tokenId);
            Token token = tokenRepository.findByTokenId(tokenId).get();

            TokenResponse response = new TokenResponse();
            response.setTokenId(token.getTokenId());
            response.setPatientId(token.getPatientId());
            response.setSlotId(token.getSlotId());
            response.setStatus(token.getStatus());
            response.setMessage("Token marked as no-show");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            TokenResponse error = new TokenResponse();
            error.setMessage("Error marking no-show: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    @PostMapping("/tokens/emergency")
    public ResponseEntity<TokenResponse> emergencyInsert(@RequestBody EmergencyTokenRequest request) {
        try {
            Token token = tokenAllocationService.emergencyInsert(
                request.getPatientId(),
                request.getDoctorId(),
                request.getPreferredSlot()
            );

            TokenResponse response = new TokenResponse();
            response.setTokenId(token.getTokenId());
            response.setPatientId(token.getPatientId());
            response.setSlotId(token.getSlotId());
            response.setDoctorId(token.getDoctorId());
            response.setSource(token.getSource());
            response.setStatus(token.getStatus());
            response.setPriorityScore(token.getPriorityScore());
            response.setCreatedAt(token.getCreatedAt());
            response.setMessage("Emergency token inserted successfully");

            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            TokenResponse error = new TokenResponse();
            error.setMessage("Error inserting emergency token: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    @GetMapping("/tokens/{tokenId}")
    public ResponseEntity<TokenResponse> getToken(@PathVariable String tokenId) {
        try {
            Token token = tokenRepository.findByTokenId(tokenId)
                .orElseThrow(() -> new Exception("Token not found"));

            TokenResponse response = new TokenResponse();
            response.setTokenId(token.getTokenId());
            response.setPatientId(token.getPatientId());
            response.setSlotId(token.getSlotId());
            response.setDoctorId(token.getDoctorId());
            response.setSource(token.getSource());
            response.setStatus(token.getStatus());
            response.setPriorityScore(token.getPriorityScore());
            response.setCreatedAt(token.getCreatedAt());
            response.setUpdatedAt(token.getUpdatedAt());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            TokenResponse error = new TokenResponse();
            error.setMessage("Error retrieving token: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }
    }

    @GetMapping("/slots/{slotId}")
    public ResponseEntity<SlotStatusResponse> getSlotStatus(@PathVariable String slotId) {
        try {
            TimeSlot slot = timeSlotRepository.findBySlotId(slotId)
                .orElseThrow(() -> new Exception("Slot not found"));

            List<Token> tokens = tokenRepository.findActiveTokensBySlot(slotId);

            SlotStatusResponse response = new SlotStatusResponse();
            response.setSlotId(slot.getSlotId());
            response.setDoctorId(slot.getDoctorId());
            response.setCapacity(slot.getCapacity());
            response.setUsed(slot.getUsedCapacity());
            response.setAvailable(slot.getAvailableCapacity());
            response.setIsFull(slot.isFull());
            response.setTokens(tokens);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            SlotStatusResponse error = new SlotStatusResponse();
            error.setTokens(e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }
    }

    @PostMapping("/slots/{slotId}/delay")
    public ResponseEntity<String> recordDelay(@PathVariable String slotId, @RequestParam Integer delayMinutes) {
        try {
            tokenAllocationService.recordDoctorDelay(slotId, delayMinutes);
            return ResponseEntity.ok("Delay recorded and slot rebalanced");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Error: " + e.getMessage());
        }
    }
}
