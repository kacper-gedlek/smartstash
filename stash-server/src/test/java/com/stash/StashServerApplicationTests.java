package com.stash;

import com.stash.model.Delivery;
import com.stash.model.DeliveryStatus;
import com.stash.model.Notification;
import com.stash.model.Stash;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:stash_test;DB_CLOSE_ON_EXIT=FALSE"
})
public class StashServerApplicationTests {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    public void testFullWorkflow() {
        // 1. Register Stash
        ResponseEntity<Stash> stashResponse = restTemplate.postForEntity(
                "/api/stashes",
                Map.of("serialNumber", "SN-999", "name", "Main Gate Stash"),
                Stash.class
        );
        assertThat(stashResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        Stash stash = stashResponse.getBody();
        assertThat(stash).isNotNull();
        assertThat(stash.getId()).isNotNull();
        assertThat(stash.getSerialNumber()).isEqualTo("SN-999");
        assertThat(stash.getName()).isEqualTo("Main Gate Stash");

        Long stashId = stash.getId();

        // 2. Register Duplicate Stash -> Should return 409 Conflict
        ResponseEntity<Map> duplicateStashResponse = restTemplate.postForEntity(
                "/api/stashes",
                Map.of("serialNumber", "SN-999", "name", "Duplicate Box"),
                Map.class
        );
        assertThat(duplicateStashResponse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // 3. Create Delivery 1
        ResponseEntity<Delivery> delivery1Response = restTemplate.postForEntity(
                "/api/stashes/" + stashId + "/deliveries",
                Map.of("description", "Shoes from Allegro"),
                Delivery.class
        );
        assertThat(delivery1Response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Delivery delivery1 = delivery1Response.getBody();
        assertThat(delivery1).isNotNull();
        assertThat(delivery1.getId()).isNotNull();
        assertThat(delivery1.getDescription()).isEqualTo("Shoes from Allegro");
        assertThat(delivery1.getStatus()).isEqualTo(DeliveryStatus.PENDING);
        assertThat(delivery1.getAccessCode()).isNotNull();

        Long delivery1Id = delivery1.getId();
        String accessCode1 = delivery1.getAccessCode();

        // 4. Create Delivery 2 to verify code is different
        ResponseEntity<Delivery> delivery2Response = restTemplate.postForEntity(
                "/api/stashes/" + stashId + "/deliveries",
                Map.of("description", "Books from Amazon"),
                Delivery.class
        );
        assertThat(delivery2Response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Delivery delivery2 = delivery2Response.getBody();
        assertThat(delivery2).isNotNull();
        assertThat(delivery2.getAccessCode()).isNotEqualTo(accessCode1);

        Long delivery2Id = delivery2.getId();

        // 5. Delete Delivery 2
        restTemplate.delete("/api/deliveries/" + delivery2Id);

        // 6. Verify Delivery 2 is deleted (getting deliveries for stash should only return Delivery 1)
        ResponseEntity<Delivery[]> deliveriesResponse = restTemplate.getForEntity(
                "/api/stashes/" + stashId + "/deliveries",
                Delivery[].class
        );
        assertThat(deliveriesResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        Delivery[] deliveries = deliveriesResponse.getBody();
        assertThat(deliveries).isNotNull();
        assertThat(deliveries).hasSize(1);
        assertThat(deliveries[0].getId()).isEqualTo(delivery1Id);

        // 7. Unlock with incorrect code -> Should fail with 401 Unauthorized
        ResponseEntity<Map> unlockFailResponse = restTemplate.postForEntity(
                "/api/stashes/SN-999/unlock",
                Map.of("accessCode", "000000"),
                Map.class
        );
        assertThat(unlockFailResponse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        // 8. Unlock with correct code -> Should succeed (200 OK)
        ResponseEntity<Map> unlockSuccessResponse = restTemplate.postForEntity(
                "/api/stashes/SN-999/unlock",
                Map.of("accessCode", accessCode1),
                Map.class
        );
        assertThat(unlockSuccessResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<?, ?> unlockBody = unlockSuccessResponse.getBody();
        assertThat(unlockBody).isNotNull();
        assertThat(unlockBody.get("success")).isEqualTo(true);
        assertThat(unlockBody.get("deliveryDescription")).isEqualTo("Shoes from Allegro");

        // 9. Verify Delivery 1 status is updated to DELIVERED
        ResponseEntity<Delivery[]> deliveriesAfterUnlockResponse = restTemplate.getForEntity(
                "/api/stashes/" + stashId + "/deliveries",
                Delivery[].class
        );
        assertThat(deliveriesAfterUnlockResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        Delivery[] deliveriesAfterUnlock = deliveriesAfterUnlockResponse.getBody();
        assertThat(deliveriesAfterUnlock).isNotNull();
        assertThat(deliveriesAfterUnlock).hasSize(1);
        assertThat(deliveriesAfterUnlock[0].getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
        assertThat(deliveriesAfterUnlock[0].getDeliveredAt()).isNotNull();

        // 10. Verify notification has been created
        ResponseEntity<Notification[]> notificationsResponse = restTemplate.getForEntity(
                "/api/stashes/" + stashId + "/notifications",
                Notification[].class
        );
        assertThat(notificationsResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        Notification[] notifications = notificationsResponse.getBody();
        assertThat(notifications).isNotNull();
        assertThat(notifications).hasSize(1);
        assertThat(notifications[0].getMessage()).contains("Shoes from Allegro");

        // 11. Trying to unlock again with the same code should now fail (status is no longer PENDING)
        ResponseEntity<Map> reUnlockResponse = restTemplate.postForEntity(
                "/api/stashes/SN-999/unlock",
                Map.of("accessCode", accessCode1),
                Map.class
        );
        assertThat(reUnlockResponse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
