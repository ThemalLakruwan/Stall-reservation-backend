package com.reservation.reservation_management_service.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class StallServiceClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${service.stall.url}")
    private String stallServiceUrl;

    private WebClient webClient() {
        return webClientBuilder.baseUrl(stallServiceUrl).build();
    }

    /**
     * Get stall price from stall service
     */
    public BigDecimal getStallPrice(String stallId) {
        try {
            StallApiResponse response = webClient().get()
                    .uri("/{id}", stallId)
                    .retrieve()
                .bodyToMono(StallApiResponse.class)
                    .block();

            StallDTO stall = response != null ? response.getData() : null;
            if (stall != null && stall.getPrice() != null) {
                return stall.getPrice();
            }
            
            log.warn("Stall price not found for ID: {}, using default", stallId);
            return BigDecimal.valueOf(5000); // Default price
            
        } catch (Exception e) {
            log.error("Failed to fetch stall price for ID: {}", stallId, e);
            // Return default price if service is unavailable
            return BigDecimal.valueOf(5000);
        }
    }

    /**
     * Check if stall exists
     */
    public boolean stallExists(String stallId) {
        try {
            StallApiResponse response = webClient().get()
                    .uri("/{id}", stallId)
                    .retrieve()
                    .bodyToMono(StallApiResponse.class)
                    .block();

            return response != null && response.getData() != null;
            
        } catch (Exception e) {
            log.error("Failed to check stall existence for ID: {}", stallId, e);
            return false;
        }
    }

    /**
     * Lock stall by setting status to RESERVED via stall-service contract endpoint.
     */
    public boolean lockStall(String stallId, String role) {
        return updateStallStatus(stallId, "RESERVED", role);
    }

    /**
     * Unlock stall by setting status back to AVAILABLE.
     */
    public boolean unlockStall(String stallId, String role) {
        return updateStallStatus(stallId, "AVAILABLE", role);
    }

    private boolean updateStallStatus(String stallId, String status, String role) {
        try {
            webClient().patch()
                    .uri("/{id}/status", stallId)
                    .header("X-User-Role", role)
                    .bodyValue(Map.of("status", status))
                    .retrieve()
                    .bodyToMono(StallApiResponse.class)
                    .block();
            return true;
        } catch (WebClientResponseException.BadRequest e) {
            log.warn("Stall {} status update to {} rejected: {}", stallId, status, e.getResponseBodyAsString());
            return false;
        } catch (Exception e) {
            log.error("Failed to update stall {} status to {}", stallId, status, e);
            return false;
        }
    }

    /**
     * Internal DTO for stall data
     */
    @lombok.Data
    private static class StallDTO {
        private Long id;
        private String name;
        private String location;
        private String size;
        private BigDecimal price;
        private String status;
    }

    @lombok.Data
    private static class StallApiResponse {
        private Boolean success;
        private String message;
        private StallDTO data;
    }
}
