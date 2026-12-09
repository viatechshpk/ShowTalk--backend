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



    @Query(value = """
    SELECT c.id, c.text, c.image_url, c.created_at,
           c.user_id AS author_id, c.program_id, u.username,
           COUNT(DISTINCT cl.id) AS like_count,
           COALESCE(BOOL_OR(cl.user_id = :userId), false) AS liked_by_me
    FROM comment c
    JOIN app_user u ON u.id = c.user_id
    LEFT JOIN comment_like cl ON cl.comment_id = c.id
    WHERE c.program_id = :programId
    GROUP BY c.id, u.username
    """, nativeQuery = true)
    Page<CommentResponse> findAllByAuthorWithLikeCount(
            @Param("programId") Long programId,
            @Param("userId") Long userId,
            Pageable pageable
    );
        //Are you sure this query is correct will have a look again togather
        @Query(
                value = """
               SELECT c.id, c.text, c.image_url, c.created_at,
                    c.user_id AS author_id, c.program_id, u.username,
                COUNT(DISTINCT cl.id) AS like_count,
                FROM comment c
                JOIN app_user u ON u.id = c.user_id
                LEFT JOIN comment_like cl ON cl.comment_id = c.id
                WHERE c.program_id = :programId
                GROUP BY c.id, u.username
        """ , nativeQuery = true
        )

        Page<CommentResponse> findCommentsWithLikeCount(
                @Param("programId") Long programId,
                Pageable pageable
        );

}
