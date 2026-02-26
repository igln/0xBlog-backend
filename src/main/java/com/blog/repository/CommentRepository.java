package com.blog.repository;

import com.blog.entity.CommentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<CommentEntity, Long> {

    List<CommentEntity> findByPostIdAndApprovedTrueOrderByCreatedAtDesc(Long postId);

    List<CommentEntity> findByPostIdOrderByCreatedAtDesc(Long postId);

    List<CommentEntity> findByApprovedFalseOrderByCreatedAtDesc();
}
