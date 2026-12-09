package com.viatech.showTalk.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;



import com.viatech.showTalk.DTO.ProgramRequest;
import com.viatech.showTalk.DTO.ProgramResponse;

import com.viatech.showTalk.entites.Status;
import com.viatech.showTalk.service.ProgramService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/programs")
public class ProgramController {


    private final ProgramService programService;

    public ProgramController(ProgramService programService) {
        this.programService = programService;
    }



    @PostMapping
    // JWT stores ROLE_MODERATOR in the scope claim. Spring Security default JWT converter adds the prefix SCOPE_,
    // so the resulting authority is SCOPE_ROLE_MODERATOR
    @PreAuthorize("hasAnyAuthority('SCOPE_ROLE_MODERATOR', 'SCOPE_ROLE_ADMIN')")
    public ResponseEntity<ProgramResponse> createProgram(

            //valid check the validation annotations of the dto, requestBody converts json object from front to a java object (ProgramRequest)
            @Valid @RequestBody ProgramRequest request,
            //access to the authenticated JWT and its claims
            @AuthenticationPrincipal Jwt jwt) {

        Long moderatorId = jwt.getClaim("userId");

        ProgramResponse response =
                programService.createProgram(request, moderatorId);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }



    @GetMapping
    public ResponseEntity<Page<ProgramResponse>> getPrograms(@RequestParam(required = false) Status status,
                                                             @PageableDefault(size = 20, sort = {"startTime", "id"})  @ParameterObject Pageable pageable) {

        Page<ProgramResponse> response;

        if (status == null) {
            response = programService.getPrograms(pageable);
        } else {
            response = programService.searchProgramsByStatus(status, pageable);
        }

        return ResponseEntity.ok(response);
    }




    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('SCOPE_ROLE_MODERATOR', 'SCOPE_ROLE_ADMIN')")
    public ResponseEntity<ProgramResponse> updateProgram(
            @PathVariable Long id,
            @Valid @RequestBody ProgramRequest request , @AuthenticationPrincipal Jwt jwt) {

        ProgramResponse response = programService.updateProgram(id, request , jwt.getClaim("userId"));
        return ResponseEntity.ok(response);
    }


    @GetMapping("/{id}")
    public ResponseEntity<ProgramResponse> getProgram(@PathVariable Long id) {
        ProgramResponse program = programService.getProgram(id);
        return ResponseEntity.ok(program);
    }



    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('SCOPE_ROLE_MODERATOR', 'SCOPE_ROLE_ADMIN')")
    public ResponseEntity<Void> deleteProgram(@PathVariable Long id , @AuthenticationPrincipal Jwt jwt) {

        programService.deleteProgram(id , jwt.getClaim("userId"));

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/manage")
    @PreAuthorize("hasAnyAuthority('SCOPE_ROLE_MODERATOR', 'SCOPE_ROLE_ADMIN')")
    public ResponseEntity<Page<ProgramResponse>> managePrograms(
                                                             @PageableDefault(size = 20, sort = {"startTime", "id"})  @ParameterObject Pageable pageable,
                                                                @AuthenticationPrincipal Jwt jwt) {

        Page<ProgramResponse> response;

        if ( jwt.getClaim("role").toString().equals("ROLE_ADMIN")) {
            getPrograms(null, pageable);
        }

            response = programService.getMyPrograms( pageable, jwt.getClaim("userId"));


        return ResponseEntity.ok(response);
    }




}
