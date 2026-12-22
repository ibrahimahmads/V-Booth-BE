package com.ibrahimahmads.github.vbooth.service.impl;

import com.ibrahimahmads.github.vbooth.dto.request.ChangePasswordRequest;
import com.ibrahimahmads.github.vbooth.dto.request.EditAccountRequest;
import com.ibrahimahmads.github.vbooth.dto.request.SetInitialPasswordRequest;
import com.ibrahimahmads.github.vbooth.dto.request.SetInitialUsernameRequest;
import com.ibrahimahmads.github.vbooth.dto.response.AccountResponse;
import com.ibrahimahmads.github.vbooth.entity.Account;
import com.ibrahimahmads.github.vbooth.exception.custom.BusinessRuleException;
import com.ibrahimahmads.github.vbooth.exception.custom.DataNotFoundException;
import com.ibrahimahmads.github.vbooth.repository.AccountRepository;
import com.ibrahimahmads.github.vbooth.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public Account save(Account account) {
        return accountRepository.save(account);
    }

    @Override
    public Boolean isEmailExist(String email) {
        return accountRepository.existsByEmail(email);
    }

    @Override
    public Boolean isUsernameExist(String username) {
        return accountRepository.existsByUsername(username);
    }

    @Override
    public Boolean isGoogleIdExist(String googleId) {
        return accountRepository.existsByGoogleId(googleId);
    }

    @Override
    public Optional<Account> getAccountByEmail(String email) {
        return accountRepository.findByEmail(email);
    }

    @Override
    public Optional<Account> getAccountByGoogleId(String googleId) {
        return accountRepository.findByGoogleId(googleId);
    }

    @Override
    public AccountResponse getAccountResponseById(UUID id) {
        return getAccountOrThrowById(id).toResponse();
    }

    @Override
    public Account getAccountEntityById(UUID id) {
        return getAccountOrThrowById(id);
    }

    @Override
    public void setInitialPassword(UUID accountId,SetInitialPasswordRequest payload) {
        Account account = getAccountOrThrowById(accountId);
        if(account.getPassword() != null){
            throw new BusinessRuleException("Anda sudah memiliki password, silakan ganti password anda");
        }
        account.setPassword(passwordEncoder.encode(payload.password()));
        accountRepository.save(account);
    }

    @Override
    public void changePassword(UUID accountId,ChangePasswordRequest payload) {
        Account account = getAccountOrThrowById(accountId);
        if(!passwordEncoder.matches(payload.oldPassword(), account.getPassword())){
            throw new BusinessRuleException("Password lama salah");
        }

        if(passwordEncoder.matches(payload.newPassword(), account.getPassword())){
            throw new BusinessRuleException("Password baru tidak boleh sama dengan password lama");
        }
        account.setPassword(passwordEncoder.encode(payload.newPassword()));
        accountRepository.save(account);
    }

    private Account getAccountOrThrowById(UUID id) {
        return accountRepository.findById(id).orElseThrow(()-> new DataNotFoundException("account with id: "+id+" not found"));
    }

    @Override
    public void setInitialUsername(UUID accountId, SetInitialUsernameRequest payload) {
        Account account = getAccountOrThrowById(accountId);
        account.setUsername(payload.username());
        accountRepository.save(account);
    }

    @Override
    public List<AccountResponse> getAll() {
        return accountRepository.findAll().stream().map(Account::toResponse).toList();
    }

    @Override
    public void deleteById(UUID id) {
        accountRepository.deleteById(id);
    }

    @Override
    public Account getAccountByEmailOrUsername(String emailOrUsername) {
        return accountRepository.findByUsernameOrEmail(emailOrUsername,emailOrUsername).orElseThrow(()-> new DataNotFoundException("Account not found"));
    }

    @Override
    public AccountResponse editProfile(UUID accountId, EditAccountRequest payload) {
        Account account = getAccountOrThrowById(accountId);
        if(!isUsernameExist(payload.username())){
            account.setUsername(payload.username());
        }
        if(!isEmailExist(payload.email())){
            account.setEmail(payload.email());
            account.setIsEmailVerified(false);
        }
        account.setName(payload.name());
        return accountRepository.save(account).toResponse();
    }
}
