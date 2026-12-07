package com.zosh.service.Impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.zosh.exception.UserException;
import com.zosh.model.CartItem;
import com.zosh.model.Product;
import com.zosh.model.Size;
import com.zosh.repository.CartItemException;
import com.zosh.repository.CartItemRepository;
import com.zosh.service.CartItemService;

@Service
public class cartItemServiceImplementation implements CartItemService {

	@Autowired
    private  CartItemRepository cartItemRepository;


    @Override
    public CartItem createCartItem(CartItem cartItem) {

        int quantity = cartItem.getQuantity();
        ensureAvailableQuantity(cartItem, quantity);

        cartItem.setPrice(cartItem.getProduct().getPrice() * quantity);

        cartItem.setDiscountedPrice(
                cartItem.getProduct().getDiscountedPrice() * quantity
        );

        return cartItemRepository.save(cartItem);
    }

    @Override
    public CartItem updateCartItem(Long userId, Long id, CartItem cartItem)
            throws CartItemException, UserException {

        CartItem item = findCartItemById(id);

        if (!userId.equals(item.getUserId())) {
            throw new UserException("You cannot update another user's cart item");
        }

        if (cartItem.getQuantity() <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }

        ensureAvailableQuantity(item, cartItem.getQuantity());
        item.setQuantity(cartItem.getQuantity());

        item.setPrice(
                item.getProduct().getPrice() * item.getQuantity()
        );

        item.setDiscountedPrice(
                item.getProduct().getDiscountedPrice() * item.getQuantity()
        );

        return cartItemRepository.save(item);
    }

    @Override
    public CartItem isCartItemExist(
            com.zosh.model.Cart cart,
            com.zosh.model.Product product,
            String size,
            Long userId) {

        return cartItemRepository.isCartItemExist(
                cart, product, size, userId
        );
    }

    @Override
    public void removeCartItem(Long userId, Long cartItemId)
            throws CartItemException, UserException {

        CartItem cartItem = findCartItemById(cartItemId);

        if (!userId.equals(cartItem.getUserId())) {
            throw new UserException("You cannot remove another user's cart item");
        }

        cartItemRepository.delete(cartItem);
    }

    @Override
    public CartItem findCartItemById(Long cartItemId)
            throws CartItemException {

        return cartItemRepository.findById(cartItemId)
                .orElseThrow(() ->
                        new CartItemException(
                                "Cart item not found with id: " + cartItemId
                        )
                );
    }

    private void ensureAvailableQuantity(CartItem cartItem, int requestedQuantity) {
        Product product = cartItem.getProduct();
        if (product == null) {
            throw new IllegalArgumentException("A product is required for this cart item.");
        }

        if (product.getSize() != null && !product.getSize().isEmpty()) {
            String requestedSize = cartItem.getSize();
            if (requestedSize == null || requestedSize.isBlank()) {
                throw new IllegalArgumentException("Select an available product size.");
            }

            Size selectedSize = product.getSize().stream()
                    .filter(size -> size.getName() != null
                            && size.getName().equalsIgnoreCase(requestedSize.trim()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "The selected product size is not available."));

            if (requestedQuantity > selectedSize.getQuantity()) {
                throw new IllegalArgumentException(
                        "The requested quantity exceeds the selected size's stock.");
            }
            return;
        }

        Integer availableQuantity = product.getQuantity();
        if (availableQuantity == null || requestedQuantity > availableQuantity) {
            throw new IllegalArgumentException(
                    "The requested quantity exceeds the product's stock.");
        }
    }
}