package com.sharewise.groups.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GroupRepository extends JpaRepository<GroupEntity, String> {

    // The groups in which a user account is a member.
    @Query("select distinct g from GroupEntity g join g.memberships m where m.accountId = :accountId")
    List<GroupEntity> findByMemberAccount(@Param("accountId") String accountId);

    @Query("select g from GroupEntity g join g.invitations i where i.code = :code")
    Optional<GroupEntity> findByInvitationCode(@Param("code") String code);
}
