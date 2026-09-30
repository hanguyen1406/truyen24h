package com.truyen24h.repository;

import com.truyen24h.model.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByTypeAndTypeIdOrderByCreatedAtDesc(String type, String typeId);
    List<Comment> findTop20ByOrderByCreatedAtDesc();
}
