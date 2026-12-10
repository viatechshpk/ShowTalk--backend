package com.viatech.showTalk.repositories;

import com.viatech.showTalk.entites.Comment;
import com.viatech.showTalk.entites.Like;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LikeRepository extends JpaRepository<Like, Long> {

    long countByComment(Comment comment);

    boolean existsByCommentIdAndUser_Id(Long commentId, Long userId);

    Like findAllByComment_IdAndUser_Id(Long commentId, Long userId);
}
