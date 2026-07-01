package com.example.irp.controller;


import com.example.irp.entity.Allocation;
import com.example.irp.repository.AllocationRepository;
import com.example.irp.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class FineScheduler {

    @Autowired
    private AllocationRepository allocationRepository;

    @Autowired
    private EmailService emailService;

    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Task executes periodically every 60 seconds to process tracking states
    @Scheduled(fixedRate = 60000)
    public void calculateDynamicFines() {
        LocalDateTime now = LocalDateTime.now();

        // BLOCK 1: Identify active records transitioning from ISSUED to OVERDUE status
        List<Allocation> activeAllocations = allocationRepository.findByStatus("ISSUED");
        for (Allocation alloc : activeAllocations) {
            if (alloc.getEndTime() != null && now.isAfter(alloc.getEndTime())) {

                alloc.setStatus("OVERDUE");
                double initialFine = 5.0;
                alloc.setFineAmount(initialFine);
                allocationRepository.save(alloc);

                // Dispatches an immediate high-priority system alert notice
                if (alloc.getUser() != null && alloc.getUser().getUserEmail() != null) {
                    String expiryStr = alloc.getEndTime().format(formatter);
                    String studentName = alloc.getUser().getUserName();
                    String resourceName = alloc.getResource() != null ? alloc.getResource().getResource_name() : "Resource";

                    // FIXED: Aligned method call name to match EmailService signature perfectly
                    emailService.sendOverdueAlertEmail(
                            alloc.getUser().getUserEmail(),
                            studentName,
                            resourceName,
                            expiryStr,
                            alloc.getId()
                    );
                    System.out.println("LOG -> Emergency status update notification processed successfully.");
                }
            }
        }

        // BLOCK 2: Update ongoing fine metrics and notify users at 2-hour milestones
        List<Allocation> overdueAllocations = allocationRepository.findByStatus("OVERDUE");
        for (Allocation alloc : overdueAllocations) {
            double currentFine = alloc.getFineAmount() != null ? alloc.getFineAmount() : 0.0;

            // Increments values continuously to maintain dynamic tracking state
            double updatedFine = currentFine + 5.0;
            alloc.setFineAmount(updatedFine);
            allocationRepository.save(alloc);

            // Time interval boundary evaluator
            if (alloc.getEndTime() != null) {
                long minutesPassed = Duration.between(alloc.getEndTime(), now).toMinutes();

                // Matches specified window durations (120, 240, 360 minutes)
               // if (minutesPassed > 0 && minutesPassed % 120 == 0) {

                // FineScheduler.java ke andar temporary test ke liye badlein:
                if (minutesPassed > 0 && minutesPassed % 3 == 0) {

                    if (alloc.getUser() != null && alloc.getUser().getUserEmail() != null) {
                        String studentName = alloc.getUser().getUserName();
                        String resourceName = alloc.getResource() != null ? alloc.getResource().getResource_name() : "Resource";

                        emailService.sendFineIncrementAlert(
                                alloc.getUser().getUserEmail(),
                                studentName,
                                resourceName,
                                updatedFine
                        );
                        System.out.println("LOG -> Standard cycle interval calculation report generated.");
                    }
                }
            }
        }
    }
}