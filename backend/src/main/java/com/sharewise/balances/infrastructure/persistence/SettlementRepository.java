package com.sharewise.balances.infrastructure.persistence;

import com.sharewise.balances.domain.Settlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface SettlementRepository extends JpaRepository<SettlementEntity, String> {
    List<SettlementEntity> findByGroupIdOrderByIdAsc(String groupId);
    List<SettlementEntity> findByGroupIdAndStatus(String groupId, Settlement.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SettlementEntity s where s.id = :id")
    Optional<SettlementEntity> findByIdForUpdate(@Param("id") String id);
}
