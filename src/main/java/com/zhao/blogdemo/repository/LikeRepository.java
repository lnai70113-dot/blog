package com.zhao.blogdemo.repository;

import com.zhao.blogdemo.entity.Like;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LikeRepository extends JpaRepository<Like, Long> {
    boolean existsByUserIdAndArticleId(Long userId, Long articleId);
    Optional<Like> findByUserIdAndArticleId(Long userId, Long articleId);
    void deleteByUserIdAndArticleId(Long userId, Long articleId);
    long countByArticleId(Long articleId);
    void deleteByArticleId(Long articleId);
}