package com.bank.controller;

import com.bank.dto.AccountRequest;
import com.bank.dto.AccountResponse;
import com.bank.dto.TransactionRequest;
import com.bank.dto.TransactionResponse;
import com.bank.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Contrôleur REST pour la gestion des comptes bancaires.
 */
@RestController
@RequestMapping("/api/v1/accounts")
@Tag(name = "Comptes Bancaires", description = "API de gestion des comptes et transactions bancaires")
public class AccountController {

    private static final Logger log = LoggerFactory.getLogger(AccountController.class);
    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @Operation(summary = "Créer un nouveau compte bancaire")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Compte créé avec succès"),
            @ApiResponse(responseCode = "400", description = "Données de création invalides"),
            @ApiResponse(responseCode = "409", description = "Email déjà utilisé par un autre compte")
    })
    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(
            @Valid @RequestBody AccountRequest request) {
        log.info("POST /api/v1/accounts — Création de compte pour : {}", request.getEmail());
        AccountResponse response = accountService.createAccount(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Lister tous les comptes bancaires")
    @ApiResponse(responseCode = "200", description = "Liste retournée avec succès")
    @GetMapping
    public ResponseEntity<List<AccountResponse>> getAllAccounts() {
        log.info("GET /api/v1/accounts — Récupération de tous les comptes");
        return ResponseEntity.ok(accountService.getAllAccounts());
    }

    @Operation(summary = "Obtenir un compte par son identifiant UUID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compte trouvé"),
            @ApiResponse(responseCode = "404", description = "Compte introuvable")
    })
    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccountById(
            @Parameter(description = "UUID du compte") @PathVariable UUID id) {
        log.info("GET /api/v1/accounts/{} — Récupération du compte", id);
        return ResponseEntity.ok(accountService.getAccountById(id));
    }

    @Operation(summary = "Effectuer un dépôt (CREDIT)")
    @PostMapping("/{id}/deposit")
    public ResponseEntity<AccountResponse> deposit(
            @Parameter(description = "UUID du compte à créditer") @PathVariable UUID id,
            @Valid @RequestBody TransactionRequest request) {
        log.info("POST /api/v1/accounts/{}/deposit — Montant : {}", id, request.getAmount());
        return ResponseEntity.ok(accountService.deposit(id, request));
    }

    @Operation(summary = "Effectuer un retrait (DEBIT)")
    @PostMapping("/{id}/withdraw")
    public ResponseEntity<AccountResponse> withdraw(
            @Parameter(description = "UUID du compte à débiter") @PathVariable UUID id,
            @Valid @RequestBody TransactionRequest request) {
        log.info("POST /api/v1/accounts/{}/withdraw — Montant : {}", id, request.getAmount());
        return ResponseEntity.ok(accountService.withdraw(id, request));
    }

    @Operation(summary = "Historique des transactions (paginé)")
    @GetMapping("/{id}/transactions")
    public ResponseEntity<Page<TransactionResponse>> getTransactions(
            @Parameter(description = "UUID du compte") @PathVariable UUID id,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {
        log.info("GET /api/v1/accounts/{}/transactions — page={}, size={}",
                id, pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(accountService.getTransactionHistory(id, pageable));
    }
}
