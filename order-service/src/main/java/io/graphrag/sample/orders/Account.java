package io.graphrag.sample.orders;

import jakarta.persistence.*;

@Entity
@Table(name = "fund_accounts")
public class Account {

    @Id
    private String id;

    @Column(name = "balance_amount", nullable = false)
    private long balance;

    public String getId() { return id; }
    public long getBalance() { return balance; }
}
