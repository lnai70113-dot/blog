-- =========================================
-- Konosuba 博客系统数据库初始化脚本
-- Database Initialization Script for Konosuba Blog
-- =========================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS blogdemo CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE blogdemo;

-- =========================================
-- 用户表 (users)
-- =========================================
DROP TABLE IF EXISTS `users`;
CREATE TABLE `users` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `username` VARCHAR(50) NOT NULL UNIQUE,
    `password` VARCHAR(255) NOT NULL,
    `nickname` VARCHAR(50),
    `email` VARCHAR(100) UNIQUE,
    `avatar` VARCHAR(255),
    `role` VARCHAR(20) NOT NULL DEFAULT 'ROLE_USER',
    `status` VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    `create_time` DATETIME NOT NULL,
    `last_login_time` DATETIME,
    INDEX `idx_username` (`username`),
    INDEX `idx_email` (`email`),
    INDEX `idx_role` (`role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- =========================================
-- 分类表 (categories)
-- =========================================
DROP TABLE IF EXISTS `categories`;
CREATE TABLE `categories` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(50) NOT NULL,
    `slug` VARCHAR(50) NOT NULL UNIQUE,
    `parent_id` BIGINT,
    `description` TEXT,
    `sort` INT DEFAULT 0,
    `icon` VARCHAR(50),
    `article_count` INT NOT NULL DEFAULT 0,
    `create_time` DATETIME NOT NULL,
    INDEX `idx_slug` (`slug`),
    INDEX `idx_parent_id` (`parent_id`),
    FOREIGN KEY (`parent_id`) REFERENCES `categories`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分类表';

-- =========================================
-- 标签表 (tags)
-- =========================================
DROP TABLE IF EXISTS `tags`;
CREATE TABLE `tags` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(50) NOT NULL UNIQUE,
    `slug` VARCHAR(50) NOT NULL UNIQUE,
    `article_count` INT NOT NULL DEFAULT 0,
    `create_time` DATETIME NOT NULL,
    INDEX `idx_slug` (`slug`),
    INDEX `idx_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='标签表';

-- =========================================
-- 文章表 (articles)
-- =========================================
DROP TABLE IF EXISTS `articles`;
CREATE TABLE `articles` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `title` VARCHAR(200) NOT NULL,
    `slug` VARCHAR(200) NOT NULL UNIQUE,
    `content` TEXT,
    `html_content` TEXT,
    `summary` VARCHAR(500),
    `cover_image` VARCHAR(255),
    `category_id` BIGINT,
    `author_id` BIGINT NOT NULL,
    `status` VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    `is_top` BOOLEAN NOT NULL DEFAULT FALSE,
    `allow_comment` BOOLEAN NOT NULL DEFAULT TRUE,
    `view_count` INT NOT NULL DEFAULT 0,
    `like_count` INT NOT NULL DEFAULT 0,
    `create_time` DATETIME NOT NULL,
    `update_time` DATETIME NOT NULL,
    `publish_time` DATETIME,
    `meta_title` VARCHAR(255),
    `meta_description` TEXT,
    `meta_keywords` VARCHAR(500),
    INDEX `idx_slug` (`slug`),
    INDEX `idx_category_id` (`category_id`),
    INDEX `idx_author_id` (`author_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_publish_time` (`publish_time`),
    FOREIGN KEY (`category_id`) REFERENCES `categories`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`author_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章表';

-- =========================================
-- 文章标签中间表 (article_tags)
-- =========================================
DROP TABLE IF EXISTS `article_tags`;
CREATE TABLE `article_tags` (
    `article_id` BIGINT NOT NULL,
    `tag_id` BIGINT NOT NULL,
    PRIMARY KEY (`article_id`, `tag_id`),
    INDEX `idx_article_id` (`article_id`),
    INDEX `idx_tag_id` (`tag_id`),
    FOREIGN KEY (`article_id`) REFERENCES `articles`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`tag_id`) REFERENCES `tags`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章标签中间表';

-- =========================================
-- 评论表 (comments)
-- =========================================
DROP TABLE IF EXISTS `comments`;
CREATE TABLE `comments` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `article_id` BIGINT NOT NULL,
    `parent_id` BIGINT,
    `user_id` BIGINT,
    `guest_name` VARCHAR(50),
    `guest_email` VARCHAR(100),
    `content` TEXT NOT NULL,
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    `like_count` INT DEFAULT 0,
    `ip_address` VARCHAR(50),
    `create_time` DATETIME NOT NULL,
    INDEX `idx_article_id` (`article_id`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_parent_id` (`parent_id`),
    INDEX `idx_status` (`status`),
    FOREIGN KEY (`article_id`) REFERENCES `articles`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评论表';

-- =========================================
-- 点赞表 (likes)
-- =========================================
DROP TABLE IF EXISTS `likes`;
CREATE TABLE `likes` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `article_id` BIGINT NOT NULL,
    `create_time` DATETIME NOT NULL,
    UNIQUE KEY `uk_user_article` (`user_id`, `article_id`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_article_id` (`article_id`),
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`article_id`) REFERENCES `articles`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='点赞表';

-- =========================================
-- 文件表 (blog_files)
-- =========================================
DROP TABLE IF EXISTS `blog_files`;
CREATE TABLE `blog_files` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `file_name` VARCHAR(255) NOT NULL,
    `file_path` VARCHAR(500) NOT NULL,
    `file_type` VARCHAR(50),
    `file_size` BIGINT,
    `uploader_id` BIGINT,
    `create_time` DATETIME NOT NULL,
    INDEX `idx_uploader_id` (`uploader_id`),
    FOREIGN KEY (`uploader_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文件表';

-- =========================================
-- 系统配置表 (settings)
-- =========================================
DROP TABLE IF EXISTS `settings`;
CREATE TABLE `settings` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `setting_key` VARCHAR(100) NOT NULL UNIQUE,
    `setting_value` TEXT,
    `description` VARCHAR(255),
    `create_time` DATETIME NOT NULL,
    `update_time` DATETIME,
    INDEX `idx_setting_key` (`setting_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表';

-- =========================================
-- 初始化管理员账号
-- 用户名: admin
-- 密码: admin123
-- 密码使用 BCrypt 加密
-- =========================================
INSERT INTO `users` (`username`, `password`, `nickname`, `email`, `role`, `status`, `create_time`) 
VALUES (
    'admin',
    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E',
    'Administrator',
    'admin@blog.com',
    'ROLE_ADMIN',
    'ACTIVE',
    NOW()
);

-- =========================================
-- 初始化示例分类
-- =========================================
INSERT INTO `categories` (`name`, `slug`, `description`, `sort`, `article_count`, `create_time`) VALUES
('技术', 'tech', '技术相关文章', 1, 0, NOW()),
('生活', 'life', '生活随笔', 2, 0, NOW()),
('随笔', 'essay', '随笔杂谈', 3, 0, NOW());

-- =========================================
-- 初始化示例标签
-- =========================================
INSERT INTO `tags` (`name`, `slug`, `article_count`, `create_time`) VALUES
('Java', 'java', 0, NOW()),
('Spring Boot', 'spring-boot', 0, NOW()),
('编程', 'programming', 0, NOW()),
('笔记', 'notes', 0, NOW());

-- =========================================
-- 初始化示例文章
-- =========================================
INSERT INTO `articles` (`title`, `slug`, `content`, `html_content`, `summary`, `category_id`, `author_id`, `status`, `view_count`, `like_count`, `create_time`, `update_time`, `publish_time`) 
VALUES (
    '欢迎来到 Konosuba',
    'welcome',
    '# 欢迎来到 Konosuba\n\n这是一个基于 Spring Boot + Thymeleaf 构建的个人博客系统。\n\n## 主要功能\n\n- 文章发布与管理\n- 分类与标签系统\n- 用户评论互动\n- Markdown 支持\n- 响应式设计\n\n欢迎大家来访！',
    '<h1>欢迎来到 Konosuba</h1><p>这是一个基于 Spring Boot + Thymeleaf 构建的个人博客系统。</p><h2>主要功能</h2><ul><li>文章发布与管理</li><li>分类与标签系统</li><li>用户评论互动</li><li>Markdown 支持</li><li>响应式设计</li></ul><p>欢迎大家来访！</p>',
    '欢迎来到 Konosuba 个人博客，这是一个基于 Spring Boot + Thymeleaf 构建的博客系统，支持 Markdown、评论互动等功能。',
    1,
    1,
    'PUBLISHED',
    100,
    5,
    NOW(),
    NOW(),
    NOW()
);

-- =========================================
-- 初始化系统配置
-- =========================================
INSERT INTO `settings` (`setting_key`, `setting_value`, `description`, `create_time`) VALUES
('site_name', 'Konosuba', '网站名称', NOW()),
('site_description', '一个技术分享博客', '网站描述', NOW()),
('site_keywords', '博客,技术,编程,Java', '网站关键词', NOW()),
('comment_need_review', 'false', '评论是否需要审核', NOW()),
('allow_register', 'true', '是否允许注册', NOW());

-- =========================================
-- 完成！
-- =========================================
