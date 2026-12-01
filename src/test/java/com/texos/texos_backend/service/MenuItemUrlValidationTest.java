package com.texos.texos_backend.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.texos.texos_backend.dto.MenuItemRequest;
import com.texos.texos_backend.entity.MenuCategory;
import com.texos.texos_backend.exception.InvalidRequestException;
import com.texos.texos_backend.repository.MenuCategoryRepository;
import com.texos.texos_backend.repository.MenuItemRepository;
import com.texos.texos_backend.repository.OrderItemRepository;
import com.texos.texos_backend.repository.RestaurantRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MenuItemUrlValidationTest {

    @Test
    void rejectsJavascriptSchemesWithMixedCaseAndEmbeddedWhitespace() {
        MenuCategoryRepository categories = mock(MenuCategoryRepository.class);
        when(categories.findByIdAndRestaurantId(3L, 7L))
                .thenReturn(Optional.of(new MenuCategory()));
        MenuItemService service = new MenuItemService(
                mock(MenuItemRepository.class),
                categories,
                mock(RestaurantRepository.class),
                mock(OrderItemRepository.class));
        MenuItemRequest request = new MenuItemRequest();
        request.setItemName("Test");
        request.setImageUrl("java\nscript:alert(1)");

        assertThrows(InvalidRequestException.class, () -> service.createItem(7L, 3L, request));
    }
}
