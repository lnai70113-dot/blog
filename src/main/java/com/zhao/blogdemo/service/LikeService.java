package com.zhao.blogdemo.service;

import com.zhao.blogdemo.entity.Article;
import com.zhao.blogdemo.entity.Like;
import com.zhao.blogdemo.entity.User;
import com.zhao.blogdemo.repository.LikeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class LikeService {
    private final LikeRepository likeRepository;
    private final ArticleService articleService;
    private final NotificationService notificationService;

    public LikeService(LikeRepository likeRepository, ArticleService articleService,
                       NotificationService notificationService) {
        this.likeRepository = likeRepository;
        this.articleService = articleService;
        this.notificationService = notificationService;
    }

    public boolean hasLiked(User user, Article article) {
        return likeRepository.existsByUserIdAndArticleId(user.getId(), article.getId());
    }

    public void toggleLike(User user, Article article) {
        if (hasLiked(user, article)) {
            likeRepository.deleteByUserIdAndArticleId(user.getId(), article.getId());
            articleService.decrementLikeCount(article);
        } else {
            Like like = new Like();
            like.setUser(user);
            like.setArticle(article);
            likeRepository.save(like);
            articleService.incrementLikeCount(article);
            // 通知文章作者
            if (article.getAuthor() != null) {
                notificationService.createNotification("LIKE", article.getAuthor(), user, article);
            }
        }
    }
}