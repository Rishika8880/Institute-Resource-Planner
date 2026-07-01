package com.example.irp.service;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;

@Service
public class SmsService {

    @Value("${twilio.account.sid}")
    private String accountSid;

    @Value("${twilio.auth.token}")
    private String authToken;

    @Value("${twilio.phone.number}")
    private String twilioPhoneNumber;

    // 🎛️ SMS TOGGLE SWITCH:
    // false = Local mode (Sirf console me print hoga, ₹0 balance kharch hoga)
    // true  = Live mode (Real SMS mobile par deliver hoga - Interview/Demo ke liye)
    private final boolean isSmsEnabled = false;

    @PostConstruct
    public void initTwilio() {
        if (isSmsEnabled) {
            Twilio.init(accountSid, authToken);
        }
    }

    public void sendSms(String toPhoneNumber, String messageBody) {
        // 🟢 LOCAL TESTING MODE (Agar switch false hai)
        if (!isSmsEnabled) {
            System.out.println("\n🌐 [SMS SIMULATION MODE ACTIVE - TWILIO BALANCE SAVED]");
            System.out.println("To: " + toPhoneNumber);
            System.out.println("Message Body:\n----------------------------------------\n" + messageBody + "\n----------------------------------------\n");
            return; // Yahin se execute hokar wapas chala jayega, Twilio API call nahi hogi
        }

        // 🔴 LIVE SMS MODE (Agar switch true hai)
        int maxRetries = 2;
        int attempt = 0;

        while (attempt <= maxRetries) {
            try {
                Message message = Message.creator(
                        new PhoneNumber(toPhoneNumber),
                        new PhoneNumber(twilioPhoneNumber),
                        messageBody
                ).create();

                System.out.println("🚀 SMS Sent Successfully! SID: " + message.getSid());
                break;

            } catch (Exception e) {
                attempt++;
                System.err.println("SMS Dispatch Attempt " + attempt + " failed: " + e.getMessage());

                if (attempt > maxRetries) {
                    System.err.println("🔴 Critical: Connection reset persistently. Check Hotspot/Network.");
                } else {
                    try {
                        Thread.sleep(1500);
                    } catch (InterruptedException ignored) {}
                }
            }
        }
    }
}