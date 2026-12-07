package com.zosh;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.zosh.model.CartItem;
import com.zosh.model.Product;
import com.zosh.model.Size;
import com.zosh.repository.CartItemRepository;
import com.zosh.service.Impl.cartItemServiceImplementation;

@ExtendWith(MockitoExtension.class)
class CartItemInventoryTest {

    @Mock
    private CartItemRepository cartItemRepository;

    @InjectMocks
    private cartItemServiceImplementation cartItemService;

    @Test
    void rejectsQuantityAboveSelectedSizeStock() {
        Product product = new Product();
        product.setSize(Set.of(new Size("M", 2)));
        CartItem item = new CartItem();
        item.setProduct(product);
        item.setSize("M");
        item.setQuantity(3);

        assertThrows(IllegalArgumentException.class,
                () -> cartItemService.createCartItem(item));
        verify(cartItemRepository, never()).save(item);
    }

    @Test
    void rejectsSizesNotAvailableForProduct() {
        Product product = new Product();
        product.setSize(Set.of(new Size("M", 2)));
        CartItem item = new CartItem();
        item.setProduct(product);
        item.setSize("L");
        item.setQuantity(1);

        assertThrows(IllegalArgumentException.class,
                () -> cartItemService.createCartItem(item));
        verify(cartItemRepository, never()).save(item);
    }
}
