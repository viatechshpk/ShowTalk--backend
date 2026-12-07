package com.viatech.showTalk.repositories;

import com.viatech.showTalk.DTO.CommentResponse;
import com.viatech.showTalk.entites.Comment;
import com.viatech.showTalk.entites.Program;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByProgram(Program program);

    Page<Comment> findAllByProgram(Program program, Pageable pageable);

    Page<Comment> findAllByProgramOrderByCreatedAtDesc(Program program, Pageable pageable);

    boolean existsByIdAndAuthor_Id(Long id, Long authorId);

    boolean existsByIdAndProgram_Id(Long id, Long programId);

    boolean existsByIdAndProgram_IdAndAuthor_Id(Long id, Long programId, Long authorId);

    @Query(
            value = """
                SELECT new com.viatech.showTalk.DTO.CommentResponse(
                    c.id,
                    c.text,
                    c.imageUrl,
                    c.createdAt,
                    a.id,
                    p.id,
                    a.username,
                    COUNT(l.id)
                )
                FROM Comment c
                JOIN c.author a
                JOIN c.program p
                LEFT JOIN c.likes l
                WHERE p.id = :programId
                GROUP BY
                    c.id,
                    c.text,
                    c.imageUrl,
                    c.createdAt,
                    a.id,
                    p.id,
                    a.username
                """,
            countQuery = """
                SELECT COUNT(c)
                FROM Comment c
                WHERE c.program.id = :programId
                """
    )    //Are you sure this query is correct will have a look again togather
    Page<CommentResponse> findAllByProgram_Id(
            @Param("programId") Long programId,
            Pageable pageable
    );


}
