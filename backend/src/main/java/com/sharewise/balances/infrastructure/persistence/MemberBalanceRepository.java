package com.sharewise.balances.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;

public interface MemberBalanceRepository extends JpaRepository<MemberBalanceEntity, Long> {
    List<MemberBalanceEntity> findByGroupId(String groupId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from MemberBalanceEntity b where b.groupId = :groupId")
    List<MemberBalanceEntity> findByGroupIdForUpdate(@Param("groupId") String groupId);
}
