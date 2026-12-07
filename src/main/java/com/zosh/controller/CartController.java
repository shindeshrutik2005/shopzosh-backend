
package com.zosh.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.zosh.exception.ProductException;
import com.zosh.exception.UserException;
import com.zosh.model.Cart;
import com.zosh.model.CartItem;
import com.zosh.model.User;
import com.zosh.repository.CartItemException;
import com.zosh.request.AddItemRequest;
import com.zosh.service.CartItemService;
import com.zosh.service.CartService;
import com.zosh.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/cart")
public class CartController {

	@Autowired
	private CartService cartService;

	@Autowired
	private CartItemService cartItemService;

	@Autowired
	private UserService userService;

	// Get logged-in user's cart
	@GetMapping
	public ResponseEntity<Cart> findUserCart(@RequestHeader("Authorization") String jwt) throws UserException {

		User user = userService.findUserProfileByJwt(jwt);

		cartService.createCart(user);
		Cart cart = cartService.findUserCart(user.getId());

		return ResponseEntity.ok(cart);
	}

	// Add product to cart
	@PostMapping("/add")
	public ResponseEntity<String> addItemToCart(@RequestBody @Valid AddItemRequest request,
			@RequestHeader("Authorization") String jwt)
			throws UserException, ProductException, CartItemException {

		User user = userService.findUserProfileByJwt(jwt);

		String response = cartService.addCartItem(user.getId(), request);

		return ResponseEntity.ok(response);
	}

	// Update cart item
	@PutMapping("/items/{cartItemId}")
	public ResponseEntity<CartItem> updateCartItem(@PathVariable Long cartItemId, @RequestBody CartItem cartItem,
			@RequestHeader("Authorization") String jwt) throws UserException, CartItemException {

		User user = userService.findUserProfileByJwt(jwt);

		CartItem updatedItem = cartItemService.updateCartItem(user.getId(), cartItemId, cartItem);

		return ResponseEntity.ok(updatedItem);
	}

	// Remove cart item
	@DeleteMapping("/items/{cartItemId}")
	public ResponseEntity<String> removeCartItem(@PathVariable Long cartItemId,
			@RequestHeader("Authorization") String jwt) throws UserException, CartItemException {

		User user = userService.findUserProfileByJwt(jwt);

		cartItemService.removeCartItem(user.getId(), cartItemId);

		return ResponseEntity.ok("Cart item removed successfully");
	}
}
