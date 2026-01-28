package com.assignmedoc.service;

import com.assignmedoc.model.entity.TimeSlot;
import com.assignmedoc.model.entity.Token;
import com.assignmedoc.model.enums.TokenSource;
import com.assignmedoc.model.enums.TokenStatus;
import com.assignmedoc.repository.TimeSlotRepository;
import com.assignmedoc.repository.TokenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class TokenAllocationService {

    @Autowired
    private TokenRepository tokenRepository;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    public Integer calculatePriorityScore(TokenSource source, Long waitingTimeSeconds) {
        int baseScore = source.getWeight();
        int waitingBonus = (int) (waitingTimeSeconds / 3600); // 1 point per hour
        return baseScore + waitingBonus;
    }

    @Transactional
    public Token allocateToken(String patientId, String doctorId, String slotId, TokenSource source) throws Exception {
        TimeSlot slot = timeSlotRepository.findBySlotId(slotId)
            .orElseThrow(() -> new Exception("Slot not found: " + slotId));

        String tokenId = generateTokenId();
        Token newToken = new Token(tokenId, patientId, slotId, doctorId, source);
        newToken.setPriorityScore(source.getWeight());

        // Check if slot has capacity
        if (!slot.isFull()) {
            // Direct allocation
            slot.setUsedCapacity(slot.getUsedCapacity() + 1);
            timeSlotRepository.save(slot);
            newToken.setStatus(TokenStatus.ACTIVE);
            return tokenRepository.save(newToken);
        }

        // Slot is full - attempt reallocation
        Token reallocatedToken = attemptReallocation(newToken, slot);
        if (reallocatedToken != null) {
            // Successfully reallocated a token, add new token
            slot.setUsedCapacity(slot.getUsedCapacity() + 1);
            timeSlotRepository.save(slot);
            newToken.setStatus(TokenStatus.ACTIVE);
            return tokenRepository.save(newToken);
        }

        // Can't reallocate - waitlist the token
        newToken.setStatus(TokenStatus.WAITLISTED);
        return tokenRepository.save(newToken);
    }

    @Transactional
    public Token attemptReallocation(Token newToken, TimeSlot slot) throws Exception {
        // Get all active tokens in the slot, sorted by priority (ascending)
        List<Token> existingTokens = tokenRepository.findActiveTokensBySlot(slot.getSlotId());

        if (existingTokens.isEmpty()) {
            return null;
        }

        // Find lowest priority token
        Token lowestPriorityToken = existingTokens.stream()
            .min(Comparator.comparingInt(Token::getPriorityScore)
                .thenComparing(Token::getCreatedAt))
            .orElse(null);

        if (lowestPriorityToken == null) {
            return null;
        }

        // If new token has higher priority, try to shift the lowest-priority token
        if (newToken.getPriorityScore() > lowestPriorityToken.getPriorityScore()) {
            List<TimeSlot> nextSlots = findNextAvailableSlots(slot.getDoctorId(), slot.getSlotId(), 3);

            for (TimeSlot nextSlot : nextSlots) {
                if (!nextSlot.isFull()) {
                    // Move the lowest priority token to next slot
                    lowestPriorityToken.setSlotId(nextSlot.getSlotId());
                    lowestPriorityToken.setUpdatedAt(LocalDateTime.now());
                    tokenRepository.save(lowestPriorityToken);

                    // Update slot capacities
                    slot.setUsedCapacity(slot.getUsedCapacity() - 1);
                    timeSlotRepository.save(slot);

                    nextSlot.setUsedCapacity(nextSlot.getUsedCapacity() + 1);
                    timeSlotRepository.save(nextSlot);

                    return lowestPriorityToken;
                }
            }
        }

        return null;
    }

    public List<TimeSlot> findNextAvailableSlots(String doctorId, String currentSlotId, Integer count) {
        List<TimeSlot> allSlots = timeSlotRepository.findSlotsByDoctorOrderedByTime(doctorId);

        List<TimeSlot> nextSlots = new ArrayList<>();
        boolean foundCurrent = false;

        for (TimeSlot slot : allSlots) {
            if (foundCurrent) {
                nextSlots.add(slot);
                if (nextSlots.size() >= count) {
                    break;
                }
            }
            if (slot.getSlotId().equals(currentSlotId)) {
                foundCurrent = true;
            }
        }

        return nextSlots;
    }

    @Transactional
    public Token emergencyInsert(String patientId, String doctorId, String slotId) throws Exception {
        TimeSlot slot = timeSlotRepository.findBySlotId(slotId)
            .orElseThrow(() -> new Exception("Slot not found: " + slotId));

        String tokenId = generateTokenId();
        Token emergencyToken = new Token(tokenId, patientId, slotId, doctorId, TokenSource.EMERGENCY);
        emergencyToken.setPriorityScore(TokenSource.EMERGENCY.getWeight());
        emergencyToken.setStatus(TokenStatus.ACTIVE);

        // If slot is full, cascade shift the lowest priority tokens
        if (slot.isFull()) {
            rebalanceForEmergency(slot, emergencyToken);
        } else {
            slot.setUsedCapacity(slot.getUsedCapacity() + 1);
            timeSlotRepository.save(slot);
        }

        return tokenRepository.save(emergencyToken);
    }

    @Transactional
    public void rebalanceForEmergency(TimeSlot slot, Token emergencyToken) throws Exception {
        List<Token> tokensToShift = new ArrayList<>();
        List<TimeSlot> nextSlots = findNextAvailableSlots(slot.getDoctorId(), slot.getSlotId(), 5);

        List<Token> activeTokens = tokenRepository.findActiveTokensBySlot(slot.getSlotId());
        activeTokens.sort(Comparator.comparingInt(Token::getPriorityScore)
            .thenComparing(Token::getCreatedAt));

        TimeSlot currentSlot = slot;
        int slotsIndex = 0;

        for (Token token : activeTokens) {
            if (token.getPriorityScore() < TokenSource.EMERGENCY.getWeight()) {
                tokensToShift.add(token);
            }
        }

        // Shift tokens to next slots
        for (Token token : tokensToShift) {
            if (slotsIndex < nextSlots.size()) {
                TimeSlot nextSlot = nextSlots.get(slotsIndex);
                if (nextSlot.getUsedCapacity() >= nextSlot.getCapacity()) {
                    slotsIndex++;
                    if (slotsIndex < nextSlots.size()) {
                        nextSlot = nextSlots.get(slotsIndex);
                    } else {
                        token.setStatus(TokenStatus.WAITLISTED);
                        tokenRepository.save(token);
                        continue;
                    }
                }

                token.setSlotId(nextSlot.getSlotId());
                token.setUpdatedAt(LocalDateTime.now());
                tokenRepository.save(token);

                nextSlot.setUsedCapacity(nextSlot.getUsedCapacity() + 1);
                timeSlotRepository.save(nextSlot);
            }
        }

        currentSlot.setUsedCapacity(currentSlot.getUsedCapacity() + 1);
        timeSlotRepository.save(currentSlot);
    }

    @Transactional
    public void handleCancellation(String tokenId) throws Exception {
        Token cancelledToken = tokenRepository.findByTokenId(tokenId)
            .orElseThrow(() -> new Exception("Token not found: " + tokenId));

        String slotId = cancelledToken.getSlotId();
        cancelledToken.markCancelled();
        tokenRepository.save(cancelledToken);

        // Update slot capacity
        TimeSlot slot = timeSlotRepository.findBySlotId(slotId)
            .orElseThrow(() -> new Exception("Slot not found: " + slotId));
        slot.setUsedCapacity(Math.max(0, slot.getUsedCapacity() - 1));
        timeSlotRepository.save(slot);

        // Promote highest priority waitlisted token
        List<Token> waitlisted = tokenRepository.findWaitlistedTokensBySlot(slotId);
        if (!waitlisted.isEmpty()) {
            Token promoted = waitlisted.get(0);
            promoted.setStatus(TokenStatus.ACTIVE);
            promoted.setUpdatedAt(LocalDateTime.now());
            tokenRepository.save(promoted);

            slot.setUsedCapacity(slot.getUsedCapacity() + 1);
            timeSlotRepository.save(slot);
        }
    }

    @Transactional
    public void handleNoShow(String tokenId) throws Exception {
        Token token = tokenRepository.findByTokenId(tokenId)
            .orElseThrow(() -> new Exception("Token not found: " + tokenId));

        token.markNoShow();
        tokenRepository.save(token);

        // Update slot and promote from waitlist
        String slotId = token.getSlotId();
        TimeSlot slot = timeSlotRepository.findBySlotId(slotId)
            .orElseThrow(() -> new Exception("Slot not found: " + slotId));
        slot.setUsedCapacity(Math.max(0, slot.getUsedCapacity() - 1));
        timeSlotRepository.save(slot);

        // Promote from waitlist
        List<Token> waitlisted = tokenRepository.findWaitlistedTokensBySlot(slotId);
        if (!waitlisted.isEmpty()) {
            Token promoted = waitlisted.get(0);
            promoted.setStatus(TokenStatus.ACTIVE);
            promoted.setUpdatedAt(LocalDateTime.now());
            tokenRepository.save(promoted);

            slot.setUsedCapacity(slot.getUsedCapacity() + 1);
            timeSlotRepository.save(slot);
        }
    }

    @Transactional
    public void recordDoctorDelay(String slotId, Integer delayMinutes) throws Exception {
        TimeSlot slot = timeSlotRepository.findBySlotId(slotId)
            .orElseThrow(() -> new Exception("Slot not found: " + slotId));

        slot.recordDelay(delayMinutes);
        timeSlotRepository.save(slot);

        // Optionally trigger rebalancing if capacity reduced below current usage
        if (slot.getUsedCapacity() > slot.getCapacity()) {
            rebalanceSlotAfterDelayReduction(slot);
        }
    }

    @Transactional
    public void rebalanceSlotAfterDelayReduction(TimeSlot slot) throws Exception {
        List<Token> activeTokens = tokenRepository.findActiveTokensBySlot(slot.getSlotId());
        activeTokens.sort(Comparator.comparingInt(Token::getPriorityScore)
            .thenComparing(Token::getCreatedAt));

        int excess = slot.getUsedCapacity() - slot.getCapacity();
        List<TimeSlot> nextSlots = findNextAvailableSlots(slot.getDoctorId(), slot.getSlotId(), 5);

        int slotIndex = 0;
        for (int i = activeTokens.size() - 1; i >= 0 && excess > 0; i--) {
            Token token = activeTokens.get(i);

            if (slotIndex < nextSlots.size()) {
                TimeSlot nextSlot = nextSlots.get(slotIndex);
                if (nextSlot.getUsedCapacity() >= nextSlot.getCapacity()) {
                    slotIndex++;
                    if (slotIndex < nextSlots.size()) {
                        nextSlot = nextSlots.get(slotIndex);
                    } else {
                        token.setStatus(TokenStatus.WAITLISTED);
                        tokenRepository.save(token);
                        excess--;
                        continue;
                    }
                }

                token.setSlotId(nextSlot.getSlotId());
                token.setUpdatedAt(LocalDateTime.now());
                tokenRepository.save(token);

                nextSlot.setUsedCapacity(nextSlot.getUsedCapacity() + 1);
                timeSlotRepository.save(nextSlot);

                excess--;
            }
        }

        slot.setUsedCapacity(slot.getCapacity());
        timeSlotRepository.save(slot);
    }

    public String generateTokenId() {
        return "T-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
