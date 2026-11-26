package com.example.BEDACS3.Service.impl;

import com.example.BEDACS3.Repository.entity.UserEntity;
import com.example.BEDACS3.Repository.impl.UserRepositoryImpl;
import com.example.BEDACS3.Service.AuthService;
import com.example.BEDACS3.Service.model.auth.*;
import com.example.BEDACS3.security.JwtUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private UserRepositoryImpl userRepository;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Override
    public AuthResponse login(LoginRequest request) {

        UserEntity userEntity =
                userRepository.findByEmail(request.getEmail());

        if (userEntity == null) {
            return new AuthResponse(
                    false,
                    "Email does not exist!",
                    null,
                    null,
                    null,
                    null
            );
        }

        if (passwordEncoder.matches(
                request.getPassword(),
                userEntity.getPassword())) {

            UserDTO userDTO = new UserDTO(
                    userEntity.getId(),
                    userEntity.getName(),
                    userEntity.getEmail(),
                    userEntity.getNumberPhone(),
                    userEntity.getAvatar()
            );

            // Generate both access token and refresh token
            String accessToken =
                    jwtUtils.generateToken(userEntity.getEmail());

            String refreshToken =
                    jwtUtils.generateRefreshToken(userEntity.getEmail());

            // Get role name
            String roleName = userRepository.getRoleName(userEntity.getRoleid());

            // Return both tokens
            return new AuthResponse(
                    true,
                    "Login successful!",
                    userDTO,
                    accessToken,
                    refreshToken,
                    roleName
            );
        }

        return new AuthResponse(
                false,
                "Incorrect password!",
                null,
                null,
                null,
                null
        );
    }

    @Override
    public AuthResponse refreshToken(
            RefreshTokenRequest request) {

        String requestRefreshToken =
                request.getRefreshToken();

        // 1. Check whether the refresh token is valid, unexpired, and of refresh type
        if (requestRefreshToken != null
                && jwtUtils.validateRefreshToken(requestRefreshToken)) {

            // 2. Get email from the old refresh token
            String email =
                    jwtUtils.getEmailFromToken(requestRefreshToken);

            // 3. Check whether the user still exists in the database
            UserEntity userEntity =
                    userRepository.findByEmail(email);

            if (userEntity != null) {

                // 4. Generate a new access token
                String newAccessToken =
                        jwtUtils.generateToken(email);

                UserDTO userDTO = new UserDTO(
                        userEntity.getId(),
                        userEntity.getName(),
                        userEntity.getEmail(),
                        userEntity.getNumberPhone(),
                        userEntity.getAvatar()
                );
                String roleName = userRepository.getRoleName(userEntity.getRoleid());

                return new AuthResponse(
                        true,
                        "Token refreshed successfully!",
                        userDTO,
                        newAccessToken,
                        requestRefreshToken,
                        roleName
                );
            }
        }

        return new AuthResponse(
                false,
                "Refresh token is invalid or expired. Please log in again!",
                null,
                null,
                null,
                null
        );
    }

    @Override
    public AuthResponse register(
            RegisterRequest request) {

        if (request == null || request.getEmail() == null || request.getEmail().isBlank()
                || request.getPassword() == null || request.getPassword().length() < 6) {
            return new AuthResponse(
                    false,
                    "Email and password (at least 6 characters) are required!",
                    null,
                    null,
                    null,
                    null
            );
        }

        // Check whether the email is already registered
        if (userRepository.existsByEmail(
                request.getEmail())) {

            return new AuthResponse(
                    false,
                    "Email is already in use!",
                    null,
                    null,
                    null,
                    null
            );
        }

        UserEntity newEntity = new UserEntity();

        newEntity.setName(
                request.getName() != null
                        ? request.getName()
                        : "New User"
        );

        newEntity.setUsername(
                request.getEmail()
        );

        newEntity.setEmail(
                request.getEmail()
        );

        newEntity.setNumberPhone(
                request.getNumberPhone()
        );

        // Role ID: 1 = ADMIN, 2 = STAFF, 3 = USER (New registrations are always USER)
        newEntity.setRoleid(3);

        // Encrypt password before saving
        String hashedPassword =
                passwordEncoder.encode(
                        request.getPassword()
                );

        newEntity.setPassword(hashedPassword);

        UserEntity savedEntity =
                userRepository.save(newEntity);

        if (savedEntity != null) {

            UserDTO userDTO = new UserDTO();

            userDTO.setId(
                    savedEntity.getId()
            );

            userDTO.setName(
                    savedEntity.getName()
            );

            userDTO.setEmail(
                    savedEntity.getEmail()
            );

            userDTO.setPhone(
                    savedEntity.getNumberPhone()
            );

            String roleName = userRepository.getRoleName(savedEntity.getRoleid());

            return new AuthResponse(
                    true,
                    "Registration successful!",
                    userDTO,
                    null,
                    null,
                    roleName
            );
        }

        return new AuthResponse(
                false,
                "Server error while saving data to the database!",
                null,
                null,
                null,
                null
        );
    }
}