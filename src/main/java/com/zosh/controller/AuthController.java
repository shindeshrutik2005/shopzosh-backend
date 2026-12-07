package com.zosh.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.zosh.config.JwtProvider;
import com.zosh.enums.Role;
import com.zosh.exception.EmailAlreadyExistsException;
import com.zosh.model.Cart;
import com.zosh.model.User;
import com.zosh.repository.UserRepository;
import com.zosh.request.LoginRequest;
import com.zosh.request.SignupRequest;
import com.zosh.response.AuthResponse;
import com.zosh.service.CartService;
import com.zosh.service.Impl.CustomeUserServiceImplementation;
import com.zosh.util.EmailNormalizer;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class AuthController {

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private JwtProvider jwtProvider;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private CustomeUserServiceImplementation customUserService;

	@Autowired
	private CartService cartService;

	@PostMapping("/signup")
	@Transactional
	public ResponseEntity<AuthResponse> createUserHandler(@Valid @RequestBody SignupRequest request)
			throws EmailAlreadyExistsException {

		String email = EmailNormalizer.normalize(request.getEmail());

		if (userRepository.findByEmail(email) != null) {
			throw new EmailAlreadyExistsException();
		}

		User user = new User();

		user.setFirstName(request.getFirstName().trim());
		user.setLastName(request.getLastName().trim());
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode(request.getPassword()));
		user.setMobile(request.getMobile());
		user.setRole(Role.ROLE_USER);

		User savedUser = userRepository.save(user);

		Cart cart = cartService.createCart(savedUser);

		UserDetails userDetails = customUserService.loadUserByUsername(email);

		Authentication authentication = new UsernamePasswordAuthenticationToken(userDetails, null,
				userDetails.getAuthorities());

		String token = jwtProvider.generateToken(authentication);

		return ResponseEntity.status(HttpStatus.CREATED).body(new AuthResponse(token, "Signup successful"));
	}

	@PostMapping("/signin")
	public ResponseEntity<AuthResponse> loginUserHandler(@Valid @RequestBody LoginRequest request) {

		String email = EmailNormalizer.normalize(request.getEmail());

		UserDetails userDetails = customUserService.loadUserByUsername(email);

		if (!passwordEncoder.matches(request.getPassword(), userDetails.getPassword())) {

			throw new BadCredentialsException("Invalid email or password");
		}

		Authentication authentication = new UsernamePasswordAuthenticationToken(userDetails, null,
				userDetails.getAuthorities());

		String token = jwtProvider.generateToken(authentication);

		return ResponseEntity.ok(new AuthResponse(token, "Signin successful"));
	}
}