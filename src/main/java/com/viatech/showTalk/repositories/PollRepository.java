package com.viatech.showTalk.repositories;

import com.viatech.showTalk.entites.Poll;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface PollRepository extends JpaRepository<Poll, Long> {

    // load lazy relation
    // order oldest to newest so that frontend doesn't have to reverse
    @EntityGraph(attributePaths = "options")
    List<Poll> findByProgram_IdOrderByIdAsc(Long programId);

    // check is open and update are done in the same query in an atomic step

    // possible issue: mod and scheduled job both close the poll
    // if we check is open in service then these two could possibly cause a race condition
    // another implementation choice could be locking, but i think conditional query is simpler
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Poll p set p.closedAt = :now where p.id = :id and p.closedAt is null")
    int closeIfOpen(@Param("id") Long id, @Param("now") Instant now);

    // used by the scheduled job
    @Query("""
       select p.id, p.program.id
       from Poll p
       where p.closedAt is null and p.closesAt is not null and p.closesAt <= :now
       """)
    List<Object[]> findExpiredOpenPolls(@Param("now") Instant now);
}
