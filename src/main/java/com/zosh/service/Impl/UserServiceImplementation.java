
package com.zosh.service.Impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.zosh.config.JwtProvider;
import com.zosh.exception.UserException;
import com.zosh.model.User;
import com.zosh.repository.UserRepository;
import com.zosh.service.UserService;
import com.zosh.util.EmailNormalizer;

@Service
public class UserServiceImplementation implements UserService {

	@Autowired
    private  UserRepository userRepository;
	
	@Autowired
    private  JwtProvider jwtProvider;

  
    @Override
    public User findUserById(Long userId) throws UserException {

        return userRepository.findById(userId)
                .orElseThrow(() -> new UserException(
                        "User not found with id: " + userId));
    }

    @Override
    public User findUserProfileByJwt(String jwt) throws UserException {

    	String email = EmailNormalizer.normalize(jwtProvider.getEmailFromToken(jwt));

        if (email == null || email.isBlank()) {
            throw new UserException("Invalid JWT token");
        }

        User user = userRepository.findByEmail(email);

        if (user == null) {
            throw new UserException("User not found with email: " + email);
        }

        return user;
    }
}
