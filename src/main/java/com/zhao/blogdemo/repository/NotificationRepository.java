package com.zhao.blogdemo.repository;

import com.zhao.blogdemo.entity.Notification;
import com.zhao.blogdemo.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByTargetUserOrderByCreateTimeDesc(User targetUser, Pageable pageable);

    long countByTargetUserAndIsRead(User targetUser, Boolean isRead);

    int countByTargetUserAndIsReadFalse(User targetUser);
}
