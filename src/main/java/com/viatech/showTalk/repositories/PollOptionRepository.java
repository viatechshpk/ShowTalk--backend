package com.viatech.showTalk.repositories;

import com.viatech.showTalk.entites.PollOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PollOptionRepository extends JpaRepository<PollOption, Long> {
    Optional<PollOption> findByIdAndPollId(Long id, Long pollId);
}
