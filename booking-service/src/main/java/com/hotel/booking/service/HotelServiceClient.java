package com.hotel.booking.service;

import com.hotel.booking.dto.ConfirmAvailabilityRequest;
import com.hotel.booking.dto.RoomDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class HotelServiceClient
{    
    private final WebClient.Builder webClientBuilder;
    
    @Value("${hotel.service.url:http://localhost:7777}")
    private String hotelServiceUrl;
    
    /* === вспомогательные методы для определения доступности комнаты в отеле
           и для получения доступных или рекомендованных комнат === */

    public List<RoomDto> getAvailableRooms(LocalDate startDate, LocalDate endDate)
    {
        log.info("Fetching available rooms from {} to {}", startDate, endDate);
        
        try
        {
            return webClientBuilder.build()
                    .get()
                    .uri(hotelServiceUrl + "/api/hotels/rooms?startDate={startDate}&endDate={endDate}", 
                         startDate, endDate)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<RoomDto>>() {})
                    .timeout(Duration.ofSeconds(5))
                    .retry(3)
                .block();
        }
        catch (Exception e)
        {
            log.error("Error fetching available rooms", e);
            throw new RuntimeException("Failed to fetch available rooms", e);
        }
    }
    
    public List<RoomDto> getRecommendedRooms(LocalDate startDate, LocalDate endDate)
    {
        log.info("Fetching recommended rooms from {} to {}", startDate, endDate);
        
        try
        {
            return webClientBuilder.build()
                    .get()
                    .uri(hotelServiceUrl + "/api/hotels/rooms/recommend?startDate={startDate}&endDate={endDate}", 
                         startDate, endDate)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<RoomDto>>() {})
                    .timeout(Duration.ofSeconds(5))
                    .retry(3)
                .block();
        }
        catch (Exception e)
        {
            log.error("Error fetching recommended rooms", e);
            throw new RuntimeException("Failed to fetch recommended rooms", e);
        }
    }
    
    public boolean confirmAvailability(Long roomId, ConfirmAvailabilityRequest request)
    {
        log.info("Confirming availability for room {} with booking {}", roomId, request.getBookingId());
        
        try
        {
            return webClientBuilder.build()
                    .post()
                    .uri(hotelServiceUrl + "/api/hotels/rooms/{id}/confirm-availability", roomId)
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(Boolean.class)
                    .timeout(Duration.ofSeconds(10))
                    .retry(2)
                .block();
        }
        catch (WebClientResponseException e)
        {
            log.error("Error confirming availability for room {}: {}", roomId, e.getMessage());
            return false;
        }
        catch (Exception e)
        {
            log.error("Error confirming availability for room {}", roomId, e);
            return false;
        }
    }
    
    public void releaseRoom(Long roomId, String bookingId)
    {
        log.info("Releasing room {} for booking {}", roomId, bookingId);
        
        try
        {
            webClientBuilder.build()
                    .post()
                    .uri(hotelServiceUrl + "/api/hotels/rooms/{id}/release?bookingId={bookingId}", 
                         roomId, bookingId)
                    .retrieve()
                    .bodyToMono(Void.class)
                    .timeout(Duration.ofSeconds(5))
                    .retry(2)
                .block();
        }
        catch (Exception e)
        {
            log.error("Error releasing room {} for booking {}", roomId, bookingId, e);
        }
    }
    
    public void confirmBooking(String bookingId)
    {
        log.info("Confirming booking {}", bookingId);
        
        try
        {
            webClientBuilder.build()
                    .post()
                    .uri(hotelServiceUrl + "/api/hotels/rooms/confirm-booking?bookingId={bookingId}", bookingId)
                    .retrieve()
                    .bodyToMono(Void.class)
                    .timeout(Duration.ofSeconds(5))
                    .retry(2)
                .block();
        }
        catch (Exception e)
        {
            log.error("Error confirming booking {}", bookingId, e);
        }
    }
}
