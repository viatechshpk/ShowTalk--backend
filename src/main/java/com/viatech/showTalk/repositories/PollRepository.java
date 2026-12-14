package com.viatech.showTalk.repositories;

import com.viatech.showTalk.entites.Poll;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface PollRepository extends JpaRepository<Poll, Long> {

    @EntityGraph(attributePaths = "options")
    List<Poll> findByProgram_IdOrderByIdAsc(Long programId);

    @Query("update Poll p set p.closedAt = :now where p.id = :id and p.closedAt is null")
    int closeIfOpen(@Param("id") Long id, @Param("now") Instant now);
}
