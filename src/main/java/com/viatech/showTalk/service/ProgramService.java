package com.viatech.showTalk.service;

import com.viatech.showTalk.DTO.ProgramRequest;
import com.viatech.showTalk.DTO.ProgramResponse;
import com.viatech.showTalk.entites.Program;

import com.viatech.showTalk.entites.Role;
import com.viatech.showTalk.entites.Status;
import com.viatech.showTalk.entites.User;
import com.viatech.showTalk.exceptions.ProgramAlreadyExistsException;
import com.viatech.showTalk.exceptions.ProgramNotFoundException;
import com.viatech.showTalk.exceptions.UserNotFoundException;
import com.viatech.showTalk.repositories.ProgramRepository;
import com.viatech.showTalk.repositories.UserRepository;
import com.viatech.showTalk.utils.mapper.ProgramMapper;

import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;

import org.springframework.security.access.AccessDeniedException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


@Service
@Slf4j
public class ProgramService {



    private final ProgramRepository programRepository;
    private final ProgramMapper programMapper;
    private final UserRepository userRepository;

    public ProgramService(ProgramRepository programRepository, ProgramMapper programMapper, UserRepository userRepository) {
        this.programRepository = programRepository;
        this.programMapper = programMapper;
        this.userRepository = userRepository;
    }


    @Transactional

    public ProgramResponse createProgram(ProgramRequest request , Long moderatorId)  {


        if (!request.endTime().isAfter(request.startTime())) {
            throw new IllegalArgumentException(
                    "End time must be after start time"
            );
        }

        if(programRepository.existsByTitle(request.title())){
            throw new ProgramAlreadyExistsException("A program with this title already exists");
        }

        User user = (User) userRepository
                .findByIdAndRoleIn(moderatorId , List.of(Role.MODERATOR, Role.ADMIN))
                .orElseThrow(() -> new UserNotFoundException("Moderator not found"));

        log.info("Creating program {}", request.title());

        Program program = new Program();
        program.setTitle(request.title());
        program.setDescription(request.description());
        program.setStartTime(request.startTime());
        program.setEndTime(request.endTime());
        program.setCategory(request.category());
        program.setImageUrl(request.imageUrl());
        program.setModerator(user);

       programRepository.save(program);

        log.info("Created program {}", program.getTitle());


        return  programMapper.programToResponse(program);



    }




    @Transactional(readOnly = true)
    public Page<ProgramResponse> getPrograms(Pageable pageable) {

        Page<Program> programs = programRepository.findAll(pageable);

        List<ProgramResponse> responses = new ArrayList<>();

        for (Program program : programs.getContent()) {
            ProgramResponse response =
                    programMapper.programToResponse(program);

            responses.add(response);
        }

        //PageImpl wraps the list into a page
        return new PageImpl<>(
                responses,
                pageable,
                programs.getTotalElements()
        );
    }


    @Transactional(readOnly = true)
    public Page<ProgramResponse> getMyPrograms(Pageable pageable , Long moderatorId) {


        Page<Program> programs = programRepository.findAllByModerator_Id(moderatorId, pageable);

        List<ProgramResponse> responses = new ArrayList<>();

        for (Program program : programs.getContent()) {
            ProgramResponse response =
                    programMapper.programToResponse(program);

            responses.add(response);
        }

        //PageImpl wraps the list into a page
        return new PageImpl<>(
                responses,
                pageable,
                programs.getTotalElements()
        );
    }





    @Transactional(readOnly = true)
    public ProgramResponse getProgram(Long id) {

        Optional<Program> result = programRepository.findById(id);

        if (result.isEmpty()) {
            throw new ProgramNotFoundException("Program not found");
        }

        Program program = result.get();




        return  programMapper.programToResponse(program);
    }


    @Transactional(readOnly = true)
    public Page<ProgramResponse> searchProgramsByStatus(Status status, Pageable pageable) {

        Instant now = Instant.now();
        Page<Program> programs;

        if (status == null) {
            programs = programRepository.findAll(pageable);

        } else if (status == Status.UPCOMING) {
            programs = programRepository.findByStartTimeAfter(now, pageable);

        } else if (status == Status.LIVE) {
            programs = programRepository
                    .findByStartTimeLessThanEqualAndEndTimeGreaterThan(now,now,pageable);

        } else {
            programs = programRepository
                    .findByEndTimeLessThanEqual(now,pageable);
        }

        List<ProgramResponse> responses = new ArrayList<>();

        for (Program program : programs.getContent()) {
            ProgramResponse response =
                    programMapper.programToResponse(program);

            responses.add(response);
        }

        return new PageImpl<>(
                responses,
                pageable,
                programs.getTotalElements()
        );
    }





    @Transactional
    public ProgramResponse updateProgram(Long id, ProgramRequest request, Long userId) {
        Program program = programRepository.findById(id)
                .orElseThrow(() -> new ProgramNotFoundException("Program not found"));

        User actor = (User) userRepository
                .findByIdAndRoleIn(userId, List.of(Role.MODERATOR, Role.ADMIN))
                .orElseThrow(() ->
                        new AccessDeniedException("Only moderators or admins can update programs"));

        boolean isAdmin = actor.getRole() == Role.ADMIN;
        boolean ownsProgram = program.getModerator().getId().equals(userId);

        if (!isAdmin && !ownsProgram) {
            throw new AccessDeniedException("You can only update your own programs");
        }

        if (!request.endTime().isAfter(request.startTime())) {
            throw new IllegalArgumentException("End time must be after start time");
        }

        if (programRepository.existsByTitleAndIdNot(request.title(), id)) {
            throw new ProgramAlreadyExistsException("A program with this title already exists");
        }

        program.setTitle(request.title());
        program.setCategory(request.category());
        program.setDescription(request.description());
        program.setStartTime(request.startTime());
        program.setImageUrl(request.imageUrl());
        program.setEndTime(request.endTime());

        Program saved = programRepository.save(program);
        log.info("Updated program {} successfully", saved.getTitle());

        return programMapper.programToResponse(saved);
    }






    @Transactional
    public void deleteProgram(Long id, Long userId) {
        Optional<Program> result = programRepository.findById(id);

        if (result.isEmpty()) {
            throw new ProgramNotFoundException("Program not found");
        }

        User actor = (User) userRepository
                .findByIdAndRoleIn(userId, List.of(Role.MODERATOR, Role.ADMIN))
                .orElseThrow(() ->
                        new AccessDeniedException("Only moderators or admins can update programs"));

        boolean isAdmin = actor.getRole() == Role.ADMIN;
        boolean ownsProgram = result.get().getModerator().getId().equals(userId);

        if (!isAdmin && !ownsProgram) {
            throw new AccessDeniedException("You can only update your own programs");
        }


        log.info("Deleting program {}", id.intValue());
        programRepository.delete(result.get());
    }



}
