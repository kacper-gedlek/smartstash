package com.stash.controller;

import com.stash.model.Delivery;
import com.stash.service.DeliveryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DeliveryController {

    @Autowired
    private DeliveryService deliveryService;

    @PostMapping("/stashes/{stashId}/deliveries")
    @ResponseStatus(HttpStatus.CREATED)
    public Delivery createDelivery(
            @PathVariable Long stashId,
            @RequestBody Map<String, String> request) {

        String description = request.get("description");
        if (description == null || description.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Opis jest wymagany.");
        }

        return deliveryService.createDelivery(stashId, description);
    }

    @GetMapping("/stashes/{stashId}/deliveries")
    public List<Delivery> getDeliveries(@PathVariable Long stashId) {
        return deliveryService.getDeliveriesForStash(stashId);
    }

    @DeleteMapping("/deliveries/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDelivery(@PathVariable Long id) {
        deliveryService.deleteDelivery(id);
    }
}
