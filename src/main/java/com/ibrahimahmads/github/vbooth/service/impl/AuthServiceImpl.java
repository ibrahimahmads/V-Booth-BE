package com.ibrahimahmads.github.vbooth.service.impl;

import com.ibrahimahmads.github.vbooth.dto.request.CreateAccountRequest;
import com.ibrahimahmads.github.vbooth.dto.request.GoogleAuthRequest;
import com.ibrahimahmads.github.vbooth.dto.request.LoginRequest;
import com.ibrahimahmads.github.vbooth.dto.response.LoginResponse;
import com.ibrahimahmads.github.vbooth.entity.Account;
import com.ibrahimahmads.github.vbooth.exception.custom.DataAlreadyExistException;
import com.ibrahimahmads.github.vbooth.security.jwt.JwtUtil;
import com.ibrahimahmads.github.vbooth.service.AccountService;
import com.ibrahimahmads.github.vbooth.service.AuthService;
import com.ibrahimahmads.github.vbooth.service.GoogleAuthService;
import com.ibrahimahmads.github.vbooth.utils.enums.Roles;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final AccountService accountService;
    private final GoogleAuthService googleAuthService;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    @Override
    public void createAccount(CreateAccountRequest payload) {
        if(accountService.isEmailExist(payload.email())){
            throw new DataAlreadyExistException("Email sudah terdaftar");
        }

        if(accountService.isUsernameExist(payload.username())){
            throw new DataAlreadyExistException("Username sudah terdaftar");
        }

        Account account = Account.builder()
                .name(payload.name().trim())
                .username(payload.username().trim().toLowerCase())
                .email(payload.email().trim().toLowerCase())
                .password(passwordEncoder.encode(payload.password()))
                .role(Roles.USER)
                .isEmailVerified(false)
                .build();
        accountService.save(account);
    }

    @Override
    public LoginResponse login(LoginRequest payload, Roles loginType) {
        String usernameOrEmail = payload.usernameOrEmail().trim().toLowerCase();
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        usernameOrEmail, payload.password()
                )
        );
        Account account = accountService.getAccountByEmailOrUsername(usernameOrEmail);
        if (Roles.USER.equals(loginType)
                && account.getRole() != Roles.USER) {
            throw new AccessDeniedException(
                    "Akses ditolak. Halaman ini hanya diperuntukkan bagi pengguna biasa."
            );
        }

        if (Roles.ADMIN.equals(loginType)
                && account.getRole() != Roles.ADMIN) {
            throw new AccessDeniedException(
                    "Akun ini tidak memiliki akses administrator."
            );
        }
        String token = jwtUtil.generateToken(authentication);
        ResponseCookie cookie = jwtUtil.generateJwtCookie(token);
        return LoginResponse.builder()
                .account(account.toResponse())
                .jwtCookie(cookie)
                .build();
    }

    @Override
    public LoginResponse loginWithGoogle(GoogleAuthRequest payload) {
        Account account = googleAuthService.loginWithCode(payload.code());
        String token = jwtUtil.generateToken(
                account.getEmail(), account.getId(), List.of(account.getRole().name()));
        ResponseCookie cookie = jwtUtil.generateJwtCookie(token);
        return LoginResponse.builder()
                .account(account.toResponse())
                .jwtCookie(cookie)
                .build();
    }
}
