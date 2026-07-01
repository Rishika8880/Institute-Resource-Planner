package com.example.irp.controller;

import com.example.irp.entity.Allocation;
import com.example.irp.repository.AllocationRepository;
import com.example.irp.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/verify")
public class AdminVerificationController {

    @Autowired
    private AllocationRepository allocationRepository;

    @Autowired
    private EmailService emailService;

    // Handle Admin confirming the physical return (Yes)
    @PostMapping("/return-yes")
    @Transactional
    public String verifyReturnYes(@RequestParam("id") int id) {
        Allocation allocation = allocationRepository.findById(id).orElse(null);

        if (allocation != null && "RETURN_PENDING_ADMIN".equalsIgnoreCase(allocation.getStatus())) {
            allocation.setStatus("RETURNED");
            allocationRepository.save(allocation);

            // Send final confirmation email back to the student
            if (allocation.getUser() != null) {
                emailService.sendStatusEmail(
                        allocation.getUser().getUserEmail(),
                        allocation.getUser().getUserName(),
                        allocation.getResource() != null ? allocation.getResource().getResource_name() : "Resource",
                        "RETURNED"
                );
            }
        }
        return "redirect:/admin/admin-request";
    }

    // Handle Admin rejecting the physical return (No)
    @PostMapping("/return-no")
    @Transactional
    public String verifyReturnNo(@RequestParam("id") int id) {
        Allocation allocation = allocationRepository.findById(id).orElse(null);

        if (allocation != null && "RETURN_PENDING_ADMIN".equalsIgnoreCase(allocation.getStatus())) {
            allocation.setStatus("ISSUED"); // Revert back to issued state
            allocationRepository.save(allocation);
        }
        return "redirect:/admin/admin-request";
    }
}
