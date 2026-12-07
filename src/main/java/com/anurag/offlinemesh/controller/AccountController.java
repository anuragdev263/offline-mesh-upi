package com.anurag.offlinemesh.controller;

import com.anurag.offlinemesh.entity.Account;
import com.anurag.offlinemesh.service.AccountService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    public record CreateAccountRequest(
            @NotBlank @Size(max = 100) String holderName,

            @NotBlank
            @Size(max = 100)
            @Pattern(regexp = "^[A-Za-z0-9._-]+@[A-Za-z0-9.-]+$")
            String vpa,

            @NotNull
            @DecimalMin("0.00")
            BigDecimal initialBalance
    ) {}

    @PostMapping
    public ResponseEntity<Account> createAccount(
            @Valid @RequestBody CreateAccountRequest request) {

        Account account = accountService.createAccount(
                request.holderName(),
                request.vpa(),
                request.initialBalance()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(account);
    }

    @PostMapping("/{vpa}/register-key")
    public ResponseEntity<?> registerPublicKey(
            @PathVariable String vpa) {

        accountService.registerPublicKey(vpa);

        return ResponseEntity.ok(
                java.util.Map.of(
                        "message", "Public key registered successfully",
                        "vpa", vpa
                )
        );
    }

    @GetMapping("/{vpa}")
    public ResponseEntity<Account> getAccount(@PathVariable String vpa) {
        return ResponseEntity.ok(accountService.getAccount(vpa));
    }

    @GetMapping
    public ResponseEntity<List<Account>> getAllAccounts() {
        return ResponseEntity.ok(accountService.getAllAccounts());
    }
}

