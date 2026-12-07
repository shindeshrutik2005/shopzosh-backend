package com.zosh.service.Impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zosh.exception.ProductException;
import com.zosh.exception.UserException;
import com.zosh.model.Cart;
import com.zosh.model.CartItem;
import com.zosh.model.Product;
import com.zosh.model.User;
import com.zosh.repository.CartItemException;
import com.zosh.repository.CartRepository;
import com.zosh.request.AddItemRequest;
import com.zosh.service.CartItemService;
import com.zosh.service.CartService;
import com.zosh.service.ProductService;

@Service
public class CartServiceImplementation implements CartService {

	@Autowired
    private  CartRepository cartRepository;
	
	@Autowired
    private  CartItemService cartItemService;
	
	@Autowired
    private  ProductService productService;


    @Override
    public Cart createCart(User user) {

        Cart existingCart = cartRepository.findByUserId(user.getId());

        if (existingCart != null) {
            return existingCart;
        }

        Cart cart = new Cart();
        cart.setUser(user);

        return cartRepository.save(cart);
    }

    @Override
    @Transactional
    public String addCartItem(Long userId, AddItemRequest req)
            throws ProductException, CartItemException, UserException {

        Cart cart = cartRepository.findByUserId(userId);

        if (cart == null) {
            throw new IllegalStateException(
                    "Cart not found for user: " + userId
            );
        }

        Product product = productService.findProductById(req.getProductId());

        if (req.getQuantity() <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero"
            );
        }

        CartItem existingItem = cartItemService.isCartItemExist(
                cart,
                product,
                req.getSize(),
                userId
        );

        if (existingItem != null) {
            CartItem updatedItem = new CartItem();
            try {
                updatedItem.setQuantity(Math.addExact(
                        existingItem.getQuantity(), req.getQuantity()));
            } catch (ArithmeticException exception) {
                throw new IllegalArgumentException(
                        "The requested quantity is too large.", exception);
            }
            cartItemService.updateCartItem(userId, existingItem.getId(), updatedItem);
            return "Item quantity updated in cart successfully";
        }

        CartItem cartItem = new CartItem();

        cartItem.setProduct(product);
        cartItem.setCart(cart);
        cartItem.setQuantity(req.getQuantity());
        cartItem.setUserId(userId);
        cartItem.setSize(req.getSize());

        cartItemService.createCartItem(cartItem);

        return "Item added to cart successfully";
    }

    @Override
    public Cart findUserCart(Long userId) {

        Cart cart = cartRepository.findByUserId(userId);

        if (cart == null) {
            throw new IllegalStateException(
                    "Cart not found for user: " + userId
            );
        }

        int totalPrice = 0;
        int totalDiscountedPrice = 0;
        int totalItem = 0;

        for (CartItem cartItem : cart.getCartItems()) {

            totalPrice += cartItem.getPrice();

            totalDiscountedPrice += cartItem.getDiscountedPrice();

            totalItem += cartItem.getQuantity();
        }

        cart.setTotalPrice(totalPrice);
        cart.setTotalDiscountedPrice(totalDiscountedPrice);
        cart.setTotalItem(totalItem);
        cart.setDiscounte(totalPrice - totalDiscountedPrice);

        return cartRepository.save(cart);
    }
}