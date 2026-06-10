package com.zhao.blogdemo.service;

import com.zhao.blogdemo.entity.Article;
import com.zhao.blogdemo.entity.ArticleStatus;
import com.zhao.blogdemo.entity.Category;
import com.zhao.blogdemo.entity.Tag;
import com.zhao.blogdemo.entity.User;
import com.zhao.blogdemo.repository.ArticleRepository;
import com.zhao.blogdemo.repository.CommentRepository;
import com.zhao.blogdemo.repository.LikeRepository;
import com.zhao.blogdemo.util.MarkdownUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final MarkdownUtil markdownUtil;
    private final LikeRepository likeRepository;
    private final CommentRepository commentRepository;

    public ArticleService(ArticleRepository articleRepository, 
                       MarkdownUtil markdownUtil,
                       LikeRepository likeRepository,
                       CommentRepository commentRepository) {
        this.articleRepository = articleRepository;
        this.markdownUtil = markdownUtil;
        this.likeRepository = likeRepository;
        this.commentRepository = commentRepository;
    }

    public Article saveArticle(Article article) {
        if (article.getContent() != null) {
            article.setHtmlContent(markdownUtil.toHtml(article.getContent()));
        }
        if (article.getStatus() == ArticleStatus.PUBLISHED && article.getPublishTime() == null) {
            article.setPublishTime(LocalDateTime.now());
        }
        return articleRepository.save(article);
    }

    public Optional<Article> getArticleById(Long id) {
        return articleRepository.findById(id);
    }

    public Optional<Article> getArticleBySlug(String slug) {
        return articleRepository.findBySlug(slug);
    }

    public Page<Article> getPublishedArticles(Pageable pageable) {
        return articleRepository.findByStatusOrderByPublishTime(ArticleStatus.PUBLISHED, pageable);
    }

    public Page<Article> getPublishedArticlesSortedBy(String sort, Pageable pageable) {
        return switch (sort) {
            case "views" -> articleRepository.findByStatusOrderByViewCount(ArticleStatus.PUBLISHED, pageable);
            case "likes" -> articleRepository.findByStatusOrderByLikeCount(ArticleStatus.PUBLISHED, pageable);
            default -> articleRepository.findByStatusOrderByPublishTime(ArticleStatus.PUBLISHED, pageable);
        };
    }

    public Page<Article> getArticlesByCategory(Category category, Pageable pageable) {
        return articleRepository.findByCategoryAndStatusOrderByIsTopDescPublishTimeDesc(category, ArticleStatus.PUBLISHED, pageable);
    }
    
    public Page<Article> getArticlesByTag(Tag tag, Pageable pageable) {
        return articleRepository.findByTagAndStatus(tag, ArticleStatus.PUBLISHED, pageable);
    }

    public Page<Article> searchArticles(String keyword, Pageable pageable) {
        return articleRepository.search(keyword, ArticleStatus.PUBLISHED, pageable);
    }

    public List<Article> getPopularArticles() {
        return articleRepository.findTop10ByStatusOrderByViewCountDesc(ArticleStatus.PUBLISHED);
    }

    public List<Article> getRecentArticles() {
        return articleRepository.findTop10ByStatusOrderByCreateTimeDesc(ArticleStatus.PUBLISHED);
    }

    public void incrementViewCount(Article article) {
        article.setViewCount(article.getViewCount() + 1);
        articleRepository.save(article);
    }

    public void incrementLikeCount(Article article) {
        article.setLikeCount(article.getLikeCount() + 1);
        articleRepository.save(article);
    }

    public void decrementLikeCount(Article article) {
        if (article.getLikeCount() > 0) {
            article.setLikeCount(article.getLikeCount() - 1);
            articleRepository.save(article);
        }
    }

    public void deleteArticle(Long id) {
        // 先删除相关的点赞
        likeRepository.deleteByArticleId(id);
        // 再删除相关的评论
        commentRepository.deleteByArticleId(id);
        // 最后删除文章
        articleRepository.deleteById(id);
    }

    public boolean existsBySlug(String slug) {
        return articleRepository.existsBySlug(slug);
    }

    public Page<Article> getAllArticles(Pageable pageable) {
        return articleRepository.findAll(pageable);
    }

    // ===== 用户相关方法 =====

    public Page<Article> getUserArticles(User author, Pageable pageable) {
        return articleRepository.findByAuthorOrderByUpdateTimeDesc(author, pageable);
    }

    public List<Article> getAllUserArticles(User author) {
        return articleRepository.findByAuthorOrderByUpdateTimeDesc(author);
    }

    public Page<Article> getUserArticlesByStatus(User author, ArticleStatus status, Pageable pageable) {
        return articleRepository.findByAuthorAndStatusOrderByUpdateTimeDesc(author, status, pageable);
    }

    public long countByAuthor(User author) {
        return articleRepository.countByAuthor(author);
    }

    public long countByAuthorAndStatus(User author, ArticleStatus status) {
        return articleRepository.countByAuthorAndStatus(author, status);
    }

    public Optional<Article> getUserArticleById(User author, Long id) {
        return articleRepository.findByIdAndAuthor(id, author);
    }

    public void deleteUserArticle(User author, Long id) {
        Article article = articleRepository.findByIdAndAuthor(id, author)
                .orElseThrow(() -> new IllegalArgumentException("文章不存在或无权操作"));
        likeRepository.deleteByArticleId(id);
        commentRepository.deleteByArticleId(id);
        articleRepository.delete(article);
    }

    public Article saveUserArticle(User author, Article article) {
        if (article.getId() != null) {
            Article existing = articleRepository.findByIdAndAuthor(article.getId(), author)
                    .orElseThrow(() -> new IllegalArgumentException("文章不存在或无权操作"));
            existing.setTitle(article.getTitle());
            existing.setSlug(article.getSlug());
            existing.setContent(article.getContent());
            existing.setHtmlContent(markdownUtil.toHtml(article.getContent()));
            existing.setSummary(article.getSummary());
            existing.setCoverImage(article.getCoverImage());
            existing.setCategory(article.getCategory());
            existing.getTags().clear();
            existing.getTags().addAll(article.getTags());
            existing.setStatus(article.getStatus());
            existing.setAllowComment(article.getAllowComment());
            if (article.getStatus() == ArticleStatus.PUBLISHED && existing.getPublishTime() == null) {
                existing.setPublishTime(LocalDateTime.now());
            }
            return articleRepository.save(existing);
        }
        article.setAuthor(author);
        article.setHtmlContent(markdownUtil.toHtml(article.getContent()));
        if (article.getStatus() == ArticleStatus.PUBLISHED) {
            article.setPublishTime(LocalDateTime.now());
        }
        article.setViewCount(0);
        article.setLikeCount(0);
        article.setIsTop(false);
        return articleRepository.save(article);
    }
}
