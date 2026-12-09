package com.viatech.showTalk.repositories;

import com.viatech.showTalk.entites.Program;
import com.viatech.showTalk.entites.Role;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.viatech.showTalk.entites.User;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;


@Repository
public interface ProgramRepository extends JpaRepository<Program, Long> {

    boolean existsByTitle(String title);


    Page<Program> findByStartTimeLessThanEqualAndEndTimeGreaterThan(Instant startTimeIsLessThan, Instant endTimeIsGreaterThan, Pageable pageable);

    Page<Program> findByStartTimeAfter(Instant startTimeAfter, Pageable pageable);

    Page<Program> findByEndTimeLessThanEqual(Instant endTimeIsLessThan, Pageable pageable);

    boolean existsByTitleAndIdNot(@NotBlank String title, Long id);

    boolean existsByIdAndModerator_Id(Long id, Long moderatorId);

    Page<Program> findAllByModerator_Id(Long moderatorId, Pageable pageable);


}
