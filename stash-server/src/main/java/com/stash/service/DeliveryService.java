package com.stash.service;

import com.stash.model.Delivery;
import com.stash.model.DeliveryStatus;
import com.stash.model.Notification;
import com.stash.model.Stash;
import com.stash.repository.DeliveryRepository;
import com.stash.repository.StashRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Service
public class DeliveryService {
    @Autowired
    private DeliveryRepository deliveryRepository;

    @Autowired
    private StashRepository stashRepository;

    @Autowired
    private NotificationService notificationService;

    private final Random random = new SecureRandom();

    public Delivery createDelivery(Long stashId, String description) {
        // Check if stash exists
        Stash stash = stashRepository.findById(stashId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stash not found with ID: " + stashId));

        String code = generateUniqueAccessCode(stashId);

        Delivery delivery = Delivery.builder()
                .stashId(stashId)
                .description(description)
                .accessCode(code)
                .status(DeliveryStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        return deliveryRepository.save(delivery);
    }

    public List<Delivery> getDeliveriesForStash(Long stashId) {
        // Validate stash exists
        stashRepository.findById(stashId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stash not found with ID: " + stashId));

        return deliveryRepository.findAllByStashId(stashId);
    }

    public void deleteDelivery(Long id) {
        Delivery delivery = deliveryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery not found with ID: " + id));

        deliveryRepository.deleteById(id);
    }

    public Delivery unlockStash(String serialNumber, String accessCode) {
        Stash stash = stashRepository.findBySerialNumber(serialNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stash not registered with serial number: " + serialNumber));

        Delivery delivery = deliveryRepository.findByStashIdAndAccessCodeAndStatus(stash.getId(), accessCode, DeliveryStatus.PENDING)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid access code for this stash"));

        // Update status to DELIVERED
        LocalDateTime now = LocalDateTime.now();
        deliveryRepository.updateStatus(delivery.getId(), DeliveryStatus.DELIVERED, now);
        delivery.setStatus(DeliveryStatus.DELIVERED);
        delivery.setDeliveredAt(now);

        // Create notification
        Notification notification = Notification.builder()
                .stashId(stash.getId())
                .deliveryId(delivery.getId())
                .message("Przesyłka '" + delivery.getDescription() + "' została pomyślnie dostarczona do Twojej skrytki '" + stash.getName() + "'.")
                .createdAt(now)
                .isRead(false)
                .build();
        notificationService.createNotification(notification);

        return delivery;
    }

    private String generateUniqueAccessCode(Long stashId) {
        String code;
        boolean isDuplicate;
        int attempts = 0;
        do {
            if (attempts > 100) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to generate a unique access code after multiple attempts");
            }
            code = String.format("%06d", random.nextInt(1000000));
            isDuplicate = deliveryRepository.findByStashIdAndAccessCodeAndStatus(stashId, code, DeliveryStatus.PENDING).isPresent();
            attempts++;
        } while (isDuplicate);

        return code;
    }
}
