package com.viatech.showTalk.repositories;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VoteRepository {
    @Query("""
           select v.option.id, count(v)
           from Vote v
           where v.poll.id = :pollId
           group by v.option.id
           """)
    List<Object[]> countByOption(@Param("pollId") Long pollId);

    @Query("select v.option.id from Vote v where v.poll.id = :pollId and v.user.id = :userId")
    Long findOptionIdByPollAndUser(@Param("pollId") Long pollId, @Param("userId") Long userId);
}
