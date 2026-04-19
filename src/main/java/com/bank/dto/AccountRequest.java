package com.bank.dto;

import com.bank.model.Account;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class AccountRequest {

    @NotBlank(message = "Le nom du proprietaire est obligatoire")
    private String ownerName;

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Format email invalide")
    private String email;

    @NotNull(message = "Le type de compte est obligatoire")
    private Account.AccountType accountType;

    private String currency = "EUR";

    public AccountRequest() {}

    public AccountRequest(String ownerName, String email, Account.AccountType accountType, String currency) {
        this.ownerName = ownerName;
        this.email = email;
        this.accountType = accountType;
        this.currency = currency;
    }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Account.AccountType getAccountType() { return accountType; }
    public void setAccountType(Account.AccountType accountType) { this.accountType = accountType; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
}
