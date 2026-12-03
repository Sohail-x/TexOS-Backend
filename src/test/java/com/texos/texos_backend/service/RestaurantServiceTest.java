package com.texos.texos_backend.service;

import com.texos.texos_backend.dto.RestaurantRegistrationRequest;
import com.texos.texos_backend.entity.Restaurant;
import com.texos.texos_backend.exception.InvalidRequestException;
import com.texos.texos_backend.repository.OwnerRepository;
import com.texos.texos_backend.repository.RestaurantRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class RestaurantServiceTest {
    @Test
    void savesValidGoogleMapsReviewLink() {
        RestaurantRepository restaurants = mock(RestaurantRepository.class);
        RestaurantService service = new RestaurantService(restaurants, mock(OwnerRepository.class));
        Restaurant restaurant = new Restaurant();
        restaurant.setId(5L);
        when(restaurants.findByIdAndOwnerId(5L, 8L)).thenReturn(Optional.of(restaurant));
        when(restaurants.save(restaurant)).thenReturn(restaurant);
        RestaurantRegistrationRequest request = request("https://g.page/r/restaurant/review");

        Restaurant updated = service.updateRestaurant(5L, 8L, request);

        assertEquals("https://g.page/r/restaurant/review", updated.getGoogleMapsUrl());
        verify(restaurants).save(restaurant);
    }

    @Test
    void rejectsNonGoogleOrInsecureReviewLinks() {
        RestaurantRepository restaurants = mock(RestaurantRepository.class);
        RestaurantService service = new RestaurantService(restaurants, mock(OwnerRepository.class));
        Restaurant restaurant = new Restaurant();
        when(restaurants.findByIdAndOwnerId(5L, 8L)).thenReturn(Optional.of(restaurant));

        assertThrows(InvalidRequestException.class,
                () -> service.updateRestaurant(5L, 8L, request("https://example.com/review")));
        verify(restaurants, never()).save(any());
    }

    @Test
    void normalizesAndPersistsGstinWhenProvided() {
        RestaurantRepository restaurants = mock(RestaurantRepository.class);
        RestaurantService service = new RestaurantService(restaurants, mock(OwnerRepository.class));
        Restaurant restaurant = new Restaurant();
        when(restaurants.findByIdAndOwnerId(5L, 8L)).thenReturn(Optional.of(restaurant));
        when(restaurants.save(restaurant)).thenReturn(restaurant);
        RestaurantRegistrationRequest request = request(null);
        request.setGstin(" 19abcde1234f1z5 ");

        Restaurant updated = service.updateRestaurant(5L, 8L, request);

        assertEquals("19ABCDE1234F1Z5", updated.getGstin());
    }

    @Test
    void explicitlyBlankGstinClearsItButAnOmittedGstinPreservesIt() {
        RestaurantRepository restaurants = mock(RestaurantRepository.class);
        RestaurantService service = new RestaurantService(restaurants, mock(OwnerRepository.class));
        Restaurant restaurant = new Restaurant();
        restaurant.setGstin("19ABCDE1234F1Z5");
        when(restaurants.findByIdAndOwnerId(5L, 8L)).thenReturn(Optional.of(restaurant));
        when(restaurants.save(restaurant)).thenReturn(restaurant);

        service.updateRestaurant(5L, 8L, request(null));
        assertEquals("19ABCDE1234F1Z5", restaurant.getGstin());

        RestaurantRegistrationRequest clearRequest = request(null);
        clearRequest.setGstin(" ");
        service.updateRestaurant(5L, 8L, clearRequest);
        assertNull(restaurant.getGstin());
    }

    private RestaurantRegistrationRequest request(String mapsUrl) {
        RestaurantRegistrationRequest request = new RestaurantRegistrationRequest();
        request.setRestaurantName("Test Restaurant");
        request.setGoogleMapsUrl(mapsUrl);
        return request;
    }
}
