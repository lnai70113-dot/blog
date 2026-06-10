package com.zhao.blogdemo.repository;

import com.zhao.blogdemo.entity.Article;
import com.zhao.blogdemo.entity.ArticleStatus;
import com.zhao.blogdemo.entity.Category;
import com.zhao.blogdemo.entity.Tag;
import com.zhao.blogdemo.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArticleRepository extends JpaRepository<Article, Long> {
    Optional<Article> findBySlug(String slug);
    Page<Article> findByStatusOrderByIsTopDescPublishTimeDesc(ArticleStatus status, Pageable pageable);
    Page<Article> findByCategoryAndStatusOrderByIsTopDescPublishTimeDesc(Category category, ArticleStatus status, Pageable pageable);
    List<Article> findTop10ByStatusOrderByViewCountDesc(ArticleStatus status);
    List<Article> findTop10ByStatusOrderByCreateTimeDesc(ArticleStatus status);
    
    @Query("SELECT a FROM Article a WHERE a.status = :status AND " +
           "(LOWER(a.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(a.content) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(a.summary) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<Article> search(@Param("keyword") String keyword, @Param("status") ArticleStatus status, Pageable pageable);
    
    boolean existsBySlug(String slug);
    
    @Query("SELECT a FROM Article a JOIN a.tags t WHERE t = :tag AND a.status = :status ORDER BY a.isTop DESC, a.publishTime DESC")
    Page<Article> findByTagAndStatus(@Param("tag") Tag tag, @Param("status") ArticleStatus status, Pageable pageable);

    // 用户相关查询
    Page<Article> findByAuthorOrderByUpdateTimeDesc(User author, Pageable pageable);

    List<Article> findByAuthorOrderByUpdateTimeDesc(User author);

    Page<Article> findByAuthorAndStatusOrderByUpdateTimeDesc(User author, ArticleStatus status, Pageable pageable);

    long countByAuthor(User author);

    long countByAuthorAndStatus(User author, ArticleStatus status);

    Optional<Article> findByIdAndAuthor(Long id, User author);

    // 排序查询
    @Query("SELECT a FROM Article a WHERE a.status = :status ORDER BY a.isTop DESC, a.viewCount DESC")
    Page<Article> findByStatusOrderByViewCount(@Param("status") ArticleStatus status, Pageable pageable);

    @Query("SELECT a FROM Article a WHERE a.status = :status ORDER BY a.isTop DESC, a.likeCount DESC")
    Page<Article> findByStatusOrderByLikeCount(@Param("status") ArticleStatus status, Pageable pageable);

    @Query("SELECT a FROM Article a WHERE a.status = :status ORDER BY a.isTop DESC, a.publishTime DESC")
    Page<Article> findByStatusOrderByPublishTime(@Param("status") ArticleStatus status, Pageable pageable);
}
