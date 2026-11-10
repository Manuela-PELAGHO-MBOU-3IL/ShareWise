package com.sharewise.balances.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntryEntity, Long> {
    List<LedgerEntryEntity> findByGroupIdOrderByEntryIndexAscIdAsc(String groupId);
    boolean existsByGroupIdAndEntryIndexAndMemberId(String groupId, int entryIndex, String memberId);
}
