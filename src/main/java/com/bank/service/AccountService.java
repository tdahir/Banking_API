package com.bank.service;

import com.bank.dto.AccountRequest;
import com.bank.dto.AccountResponse;
import com.bank.dto.TransactionRequest;
import com.bank.dto.TransactionResponse;
import com.bank.model.Account;
import com.bank.model.Transaction;
import com.bank.repository.AccountRepository;
import com.bank.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service métier principal pour la gestion des comptes bancaires.
 */
@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    public AccountService(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public AccountResponse createAccount(AccountRequest request) {
        log.info("Création de compte pour : {}", request.getEmail());

        if (accountRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException(
                    "EMAIL_ALREADY_EXISTS: Un compte avec l'email '" + request.getEmail() + "' existe déjà.");
        }

        Account account = Account.builder()
                .ownerName(request.getOwnerName())
                .email(request.getEmail())
                .accountType(request.getAccountType())
                .currency(request.getCurrency() != null && !request.getCurrency().isBlank()
                        ? request.getCurrency().toUpperCase()
                        : "EUR")
                .status(Account.AccountStatus.ACTIVE)
                .build();

        Account saved = accountRepository.save(account);
        log.info("Compte créé avec succès : numéro={}", saved.getAccountNumber());
        return AccountResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAllAccounts() {
        log.info("Récupération de tous les comptes");
        return accountRepository.findAll()
                .stream()
                .map(AccountResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountById(UUID id) {
        log.info("Récupération du compte : id={}", id);
        Account account = findAccountOrThrow(id);
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse deposit(UUID accountId, TransactionRequest request) {
        log.info("Dépôt de {} {} sur le compte {}", request.getAmount(), "EUR", accountId);

        Account account = findAccountOrThrow(accountId);
        validateAccountIsActive(account);

        account.setBalance(account.getBalance().add(request.getAmount()));
        accountRepository.save(account);

        recordTransaction(account, Transaction.TransactionType.CREDIT, request);

        log.info("Dépôt réussi. Nouveau solde : {} {}", account.getBalance(), account.getCurrency());
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse withdraw(UUID accountId, TransactionRequest request) {
        log.info("Retrait de {} {} depuis le compte {}", request.getAmount(), "EUR", accountId);

        Account account = findAccountOrThrow(accountId);
        validateAccountIsActive(account);

        if (account.getBalance().compareTo(request.getAmount()) < 0) {
            log.warn("Solde insuffisant pour le compte {} : solde={}, demande={}",
                    accountId, account.getBalance(), request.getAmount());
            throw new RuntimeException(
                    "INSUFFICIENT_FUNDS: Solde insuffisant. Disponible: "
                            + account.getBalance() + " | Demandé: " + request.getAmount());
        }

        account.setBalance(account.getBalance().subtract(request.getAmount()));
        accountRepository.save(account);

        recordTransaction(account, Transaction.TransactionType.DEBIT, request);

        log.info("Retrait réussi. Nouveau solde : {} {}", account.getBalance(), account.getCurrency());
        return AccountResponse.from(account);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactionHistory(UUID accountId, Pageable pageable) {
        findAccountOrThrow(accountId);
        return transactionRepository
                .findByAccountIdOrderByCreatedAtDesc(accountId, pageable)
                .map(TransactionResponse::from);
    }

    private Account findAccountOrThrow(UUID id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "ACCOUNT_NOT_FOUND: Aucun compte trouvé avec l'identifiant: " + id));
    }

    private void validateAccountIsActive(Account account) {
        if (account.getStatus() != Account.AccountStatus.ACTIVE) {
            throw new RuntimeException(
                    "ACCOUNT_NOT_ACTIVE: Le compte " + account.getAccountNumber()
                            + " est " + account.getStatus() + " et ne peut pas effectuer de transactions.");
        }
    }

    private void recordTransaction(Account account,
            Transaction.TransactionType type,
            TransactionRequest request) {
        Transaction transaction = Transaction.builder()
                .account(account)
                .type(type)
                .amount(request.getAmount())
                .balanceAfter(account.getBalance())
                .description(request.getDescription())
                .reference(request.getReference())
                .build();
        transactionRepository.save(transaction);
    }
}