package com.stash.controller;

import com.stash.model.Delivery;
import com.stash.model.Stash;
import com.stash.repository.StashRepository;
import com.stash.service.DeliveryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stashes")
public class StashController {

    @Autowired
    private StashRepository stashRepository;

    @Autowired
    private DeliveryService deliveryService;

    @PostMapping
    public Stash registerStash(@RequestBody Map<String, String> request) {
        String serialNumber = request.get("serialNumber");
        String name = request.get("name");

        if (serialNumber == null || serialNumber.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Numer seryjny jest wymagany");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nazwa jest wymagana");
        }

        // Check if serial number already registered
        if (stashRepository.findBySerialNumber(serialNumber).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Skrytka o podanym numerze seryjnym jest juz zarejestrowana");
        }

        Stash stash = Stash.builder()
                .serialNumber(serialNumber)
                .name(name)
                .registeredAt(LocalDateTime.now())
                .build();

        return stashRepository.save(stash);
    }

    @GetMapping
    public List<Stash> getAllStashes() {
        return stashRepository.findAll();
    }

    @PostMapping("/{serialNumber}/unlock")
    public Map<String, Object> unlockStash(
            @PathVariable String serialNumber,
            @RequestBody Map<String, String> request) {

        String accessCode = request.get("accessCode");
        if (accessCode == null || accessCode.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kod dostepu jest wymagany");
        }

        Delivery delivery = deliveryService.unlockStash(serialNumber, accessCode);

        return Map.of(
                "success", true,
                "message", "Dostep przyznany. Skrytka otwarta.",
                "deliveryDescription", delivery.getDescription());
    }
}
