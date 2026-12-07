
package com.zosh.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.zosh.exception.UserException;
import com.zosh.model.Address;
import com.zosh.model.User;
import com.zosh.repository.AddressRepository;
import com.zosh.request.CreateAddressRequest;
import com.zosh.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final AddressRepository addressRepository;

    public UserController(
            UserService userService,
            AddressRepository addressRepository) {
        this.userService = userService;
        this.addressRepository = addressRepository;
    }

    // Get logged-in user's profile
    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getUserProfile(
            @RequestHeader("Authorization") String jwt)
            throws UserException {

        User user = userService.findUserProfileByJwt(jwt);

        Map<String, Object> profile = new HashMap<>();

        profile.put("id", user.getId());
        profile.put("firstName", user.getFirstName());
        profile.put("lastName", user.getLastName());
        profile.put("email", user.getEmail());
        profile.put("mobile", user.getMobile());
        profile.put("role", user.getRole());

        return ResponseEntity.ok(profile);
    }

    @PostMapping("/address")
    public ResponseEntity<Address> createAddress(
            @Valid @RequestBody CreateAddressRequest request,
            @RequestHeader("Authorization") String jwt)
            throws UserException {

        User user = userService.findUserProfileByJwt(jwt);

        Address address = new Address();
        address.setFirstName(request.getFirstName());
        address.setLastName(request.getLastName());
        address.setStreetAddress(request.getStreetAddress());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setZipCode(request.getZipCode());
        address.setMobile(request.getMobile());
        address.setUser(user);

        Address savedAddress = addressRepository.save(address);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedAddress);
    }
}
