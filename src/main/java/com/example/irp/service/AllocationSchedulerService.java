package com.example.irp.service;

import com.example.irp.entity.Allocation;
import com.example.irp.repository.AllocationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class AllocationSchedulerService {

    @Autowired
    private AllocationRepository allocationRepository;

    @Autowired
    private EmailService emailService;

    // Har 60 seconds (1 min) me automatic check aur fine update karega
    @Scheduled(fixedRate = 60000)
    public void checkAndTriggerOverdueAllocations() {
        LocalDateTime now = LocalDateTime.now();
        List<Allocation> activeAllocations = allocationRepository.findAll();

        System.out.println("🔄 LOG -> Background Scanner running at: " + now);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

        for (Allocation allocation : activeAllocations) {
            String currentStatus = allocation.getStatus();

            // 🌟 Important: ISSUED aur OVERDUE dono status ko check karenge
            if ("ISSUED".equalsIgnoreCase(currentStatus) || "OVERDUE".equalsIgnoreCase(currentStatus)) {
                try {
                    LocalDateTime targetEndTime = null;

                    if (allocation.getEndTime() != null) {
                        targetEndTime = allocation.getEndTime();
                    } else if (allocation.getDateTime() != null && !allocation.getDateTime().isEmpty()) {
                        targetEndTime = LocalDateTime.parse(allocation.getDateTime().trim(), formatter);
                    }

                    // 🔥 CRITICAL COMPARE: Agar current time end_time ke BAAD ka hai
                    if (targetEndTime != null && now.isAfter(targetEndTime)) {

                        // Tarika 1: Agar status pehle ISSUED tha, toh pehle use OVERDUE mark karo aur mail bhejo
                        if ("ISSUED".equalsIgnoreCase(currentStatus)) {
                            allocation.setStatus("OVERDUE");
                            System.out.println("🔥 SUCCESS -> ID: " + allocation.getId() + " [" + allocation.getResourceName() + "] is now AUTOMATIC OVERDUE!");

                            // Alert Email Trigger (Sirf ek baar jayega jab status badlega)
                            if (allocation.getUser() != null) {
                                emailService.sendOverdueAlertEmail(
                                        allocation.getUser().getUserEmail().trim(),
                                        allocation.getUser().getUserName(),
                                        allocation.getResourceName(),
                                        targetEndTime.toString(),
                                        allocation.getId()
                                );
                            }
                        }

                        // Tarika 2: 💰 DYNAMIC FINE CALCULATION (Har minute live calculate hoga)
                        // Maan lijiye ₹5 per minute late fees hai:
                        long lateMinutes = Duration.between(targetEndTime, now).toMinutes();
                        double fineRatePerMinute = 5.0;
                        double totalFine = lateMinutes * fineRatePerMinute;

                        // Entity me fine amount set karke save karo
                        allocation.setFineAmount(totalFine);
                        allocationRepository.save(allocation);

                        System.out.println("💰 LIVE FINE UPDATE -> ID: " + allocation.getId() + " Fine: ₹" + totalFine + " (Late: " + lateMinutes + " mins)");
                    }
                } catch (Exception e) {
                    System.out.println("⚠️ Parsing error for Allocation ID: " + allocation.getId() + " -> " + e.getMessage());
                }
            }
        }
    }
}