package com.sharewise.balances.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupLedgerRepository
        extends JpaRepository<GroupLedgerEntity, String> {
}