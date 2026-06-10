package com.zhao.blogdemo.service;

import com.zhao.blogdemo.entity.Article;
import com.zhao.blogdemo.entity.Notification;
import com.zhao.blogdemo.entity.User;
import com.zhao.blogdemo.repository.NotificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public Notification createNotification(String type, User targetUser, User fromUser, Article article) {
        // 不给自己发通知
        if (targetUser.getId().equals(fromUser.getId())) {
            return null;
        }
        Notification notification = new Notification();
        notification.setType(type);
        notification.setTargetUser(targetUser);
        notification.setFromUser(fromUser);
        notification.setArticle(article);
        notification.setIsRead(false);
        return notificationRepository.save(notification);
    }

    public Page<Notification> getUserNotifications(User user, Pageable pageable) {
        return notificationRepository.findByTargetUserOrderByCreateTimeDesc(user, pageable);
    }

    public long getUnreadCount(User user) {
        return notificationRepository.countByTargetUserAndIsRead(user, false);
    }

    public void markAllAsRead(User user) {
        Page<Notification> page = notificationRepository.findByTargetUserOrderByCreateTimeDesc(
                user, Pageable.unpaged());
        page.forEach(n -> {
            n.setIsRead(true);
            notificationRepository.save(n);
        });
    }

    public void markAsRead(Long notificationId, User user) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getTargetUser().getId().equals(user.getId())) {
                n.setIsRead(true);
                notificationRepository.save(n);
            }
        });
    }
}
