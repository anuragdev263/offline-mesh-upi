package com.anurag.offlinemesh.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "account_public_keys",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_account_public_key",
                columnNames = "account_id"
        )
)
public class AccountPublicKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "account_id",
            nullable = false,
            unique = true
    )
    private Account account;

    @Column(nullable = false, length = 2000)
    private String publicKey;

    @Column(nullable = false)
    private Instant createdAt;

    protected AccountPublicKey() {
    }

    public AccountPublicKey(Account account, String publicKey) {
        this.account = account;
        this.publicKey = publicKey;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Account getAccount() {
        return account;
    }

    public String getPublicKey() {
        return publicKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}