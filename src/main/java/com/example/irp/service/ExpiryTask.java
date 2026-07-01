package com.example.irp.service;

import com.example.irp.entity.Allocation;
import com.example.irp.entity.Resource;
import com.example.irp.repository.AllocationRepository;
import com.example.irp.repository.ResourceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ExpiryTask {
    @Autowired private AllocationRepository allocationRepository;
    @Autowired private ResourceRepository resourceRepository;

    @Scheduled(fixedRate = 60000) // Har 1 minute mein check karega
    @Transactional
    public void autoRejectExpiredRequests() {

        // ========================================================
        // 1. TESTING MODE (UNCOMMENT THIS & COMMENT THE HOURS LINE)
        // ========================================================
        LocalDateTime limit = LocalDateTime.now().minusMinutes(2); // 2 Minute expiry


        // ========================================================
        // 2. PRODUCTION MODE (UNCOMMENT THIS & COMMENT THE MINUTES LINE)
        // ========================================================
        // LocalDateTime limit = LocalDateTime.now().minusHours(2); // 2 Ghante expiry

        List<Allocation> expiredRequests = allocationRepository.findExpiredByApprovalTime(limit);

        for (Allocation alloc : expiredRequests) {

            // 1. Resource Quantity wapas badhayein
            Resource res = alloc.getResource();
            if (res != null) {
                res.setQuantity(res.getQuantity() + alloc.getQuantity());
                resourceRepository.save(res);
            }

            // 2. Status TIME_EXPIRED set karein
            alloc.setStatus("TIME_EXPIRED");
            allocationRepository.save(alloc);

            System.out.println("⏳ Auto-expired request ID: " + alloc.getId() + " - Status updated to TIME_EXPIRED");
        }
    }
}