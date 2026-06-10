package com.zhao.blogdemo.repository;

import com.zhao.blogdemo.entity.Article;
import com.zhao.blogdemo.entity.Comment;
import com.zhao.blogdemo.entity.CommentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByArticleAndParentIsNullAndStatusOrderByCreateTimeDesc(Article article, CommentStatus status);
    Page<Comment> findByStatusOrderByCreateTimeDesc(CommentStatus status, Pageable pageable);
    Page<Comment> findAllByOrderByCreateTimeDesc(Pageable pageable);
    long countByStatus(CommentStatus status);
    void deleteByArticleId(Long articleId);
}
