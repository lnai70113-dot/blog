package com.zhao.blogdemo.controller;

import com.zhao.blogdemo.entity.*;
import com.zhao.blogdemo.service.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Controller
public class HomeController {

    private final ArticleService articleService;
    private final CategoryService categoryService;
    private final TagService tagService;
    private final CommentService commentService;
    private final UserService userService;
    private final LikeService likeService;
    private final NotificationService notificationService;

    public HomeController(ArticleService articleService, CategoryService categoryService,
                         TagService tagService, CommentService commentService,
                         UserService userService, LikeService likeService,
                         NotificationService notificationService) {
        this.articleService = articleService;
        this.categoryService = categoryService;
        this.tagService = tagService;
        this.commentService = commentService;
        this.userService = userService;
        this.likeService = likeService;
        this.notificationService = notificationService;
    }

    @GetMapping({"/", "/home"})
    public String home(@RequestParam(defaultValue = "0") int page,
                      @RequestParam(defaultValue = "10") int size,
                      @RequestParam(defaultValue = "time") String sort,
                      @AuthenticationPrincipal UserDetails userDetails,
                      Model model) {
        Pageable pageable = PageRequest.of(page, size);
        model.addAttribute("articles", articleService.getPublishedArticlesSortedBy(sort, pageable));
        model.addAttribute("sort", sort);
        model.addAttribute("popularArticles", articleService.getPopularArticles());
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("tags", tagService.getAllTags());
        addAuthInfo(model, userDetails);
        return "index";
    }

    @GetMapping("/article/{slug}")
    public String articleDetail(@PathVariable String slug,
                                @AuthenticationPrincipal UserDetails userDetails,
                                Model model) {
        Optional<Article> articleOpt = articleService.getArticleBySlug(slug);
        if (articleOpt.isEmpty()) return "error/404";
        Article article = articleOpt.get();

        articleService.incrementViewCount(article);

        model.addAttribute("article", article);
        model.addAttribute("comments", commentService.getCommentsByArticle(article));
        model.addAttribute("popularArticles", articleService.getPopularArticles());
        model.addAttribute("categories", categoryService.getAllCategories());

        if (userDetails != null) {
            Optional<User> userOpt = userService.getUserByUsername(userDetails.getUsername());
            if (userOpt.isPresent()) {
                model.addAttribute("liked", likeService.hasLiked(userOpt.get(), article));
            } else {
                model.addAttribute("liked", false);
            }
        } else {
            model.addAttribute("liked", false);
        }

        addAuthInfo(model, userDetails);
        return "article/detail";
    }

    @PostMapping("/article/{slug}/like")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> toggleLike(@PathVariable String slug,
                                                           @AuthenticationPrincipal UserDetails userDetails) {
        Map<String, Object> result = new HashMap<>();
        if (userDetails == null) {
            result.put("redirect", "/login");
            return ResponseEntity.ok(result);
        }

        Optional<Article> articleOpt = articleService.getArticleBySlug(slug);
        if (articleOpt.isEmpty()) {
            result.put("error", "文章不存在");
            return ResponseEntity.ok(result);
        }

        Optional<User> userOpt = userService.getUserByUsername(userDetails.getUsername());
        if (userOpt.isEmpty()) {
            result.put("redirect", "/login");
            return ResponseEntity.ok(result);
        }

        likeService.toggleLike(userOpt.get(), articleOpt.get());

        Article updated = articleService.getArticleBySlug(slug).orElse(articleOpt.get());
        boolean liked = likeService.hasLiked(userOpt.get(), updated);

        result.put("success", true);
        result.put("liked", liked);
        result.put("likeCount", updated.getLikeCount());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/article/{slug}/comment")
    public String addComment(@PathVariable String slug,
                            @RequestParam String content,
                            @AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) return "redirect:/login";

        Optional<Article> articleOpt = articleService.getArticleBySlug(slug);
        if (articleOpt.isEmpty()) return "error/404";

        Optional<User> user = userService.getUserByUsername(userDetails.getUsername());
        if (user.isPresent()) {
            Comment comment = new Comment();
            comment.setArticle(articleOpt.get());
            comment.setUser(user.get());
            comment.setContent(content);
            comment.setStatus(CommentStatus.APPROVED);
            commentService.saveComment(comment);

            // 通知文章作者
            if (articleOpt.get().getAuthor() != null) {
                notificationService.createNotification("COMMENT",
                        articleOpt.get().getAuthor(), user.get(), articleOpt.get());
            }
        }

        return "redirect:/article/" + slug;
    }

    // ==================== 通知 ====================

    @GetMapping("/notifications")
    public String notifications(@AuthenticationPrincipal UserDetails userDetails,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "20") int size,
                                Model model) {
        if (userDetails == null) return "redirect:/login";
        Optional<User> userOpt = userService.getUserByUsername(userDetails.getUsername());
        if (userOpt.isEmpty()) return "redirect:/login";

        Pageable pageable = PageRequest.of(page, size);
        model.addAttribute("notifications", notificationService.getUserNotifications(userOpt.get(), pageable));
        addAuthInfo(model, userDetails);
        return "notifications";
    }

    @PostMapping("/notifications/read-all")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> markAllRead(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) return ResponseEntity.status(401).build();
        Optional<User> userOpt = userService.getUserByUsername(userDetails.getUsername());
        userOpt.ifPresent(u -> notificationService.markAllAsRead(u));
        return ResponseEntity.ok(Map.of("success", true));
    }

    // ==================== 分类/标签/搜索 ====================

    @GetMapping("/category/{slug}")
    public String categoryArticles(@PathVariable String slug,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "10") int size,
                                   @AuthenticationPrincipal UserDetails userDetails,
                                   Model model) {
        Optional<Category> category = categoryService.getCategoryBySlug(slug);
        if (category.isEmpty()) return "error/404";
        Pageable pageable = PageRequest.of(page, size);
        model.addAttribute("category", category.get());
        model.addAttribute("articles", articleService.getArticlesByCategory(category.get(), pageable));
        model.addAttribute("categories", categoryService.getAllCategories());
        addAuthInfo(model, userDetails);
        return "category/articles";
    }

    @GetMapping("/tag/{slug}")
    public String tagArticles(@PathVariable String slug,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "10") int size,
                              @AuthenticationPrincipal UserDetails userDetails,
                              Model model) {
        Optional<Tag> tag = tagService.getTagBySlug(slug);
        if (tag.isEmpty()) return "error/404";
        Pageable pageable = PageRequest.of(page, size);
        model.addAttribute("tag", tag.get());
        model.addAttribute("articles", articleService.getArticlesByTag(tag.get(), pageable));
        model.addAttribute("categories", categoryService.getAllCategories());
        addAuthInfo(model, userDetails);
        return "tag/articles";
    }

    @GetMapping("/search")
    public String search(@RequestParam String keyword,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size,
                        @AuthenticationPrincipal UserDetails userDetails,
                        Model model) {
        Pageable pageable = PageRequest.of(page, size);
        model.addAttribute("keyword", keyword);
        model.addAttribute("articles", articleService.searchArticles(keyword, pageable));
        addAuthInfo(model, userDetails);
        return "search/results";
    }

    @GetMapping("/about")
    public String about(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        addAuthInfo(model, userDetails);
        return "about";
    }

    @GetMapping("/links")
    public String links(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        addAuthInfo(model, userDetails);
        return "links";
    }

    // ==================== 辅助方法 ====================

    private void addAuthInfo(Model model, UserDetails userDetails) {
        if (userDetails != null) {
            model.addAttribute("principal", userDetails);
            model.addAttribute("isAdmin", AuthorityUtils.authorityListToSet(
                    userDetails.getAuthorities()).contains("ROLE_ADMIN"));
            Optional<User> userOpt = userService.getUserByUsername(userDetails.getUsername());
            if (userOpt.isPresent()) {
                long unread = notificationService.getUnreadCount(userOpt.get());
                model.addAttribute("unreadCount", unread);
                model.addAttribute("unreadDisplay", unread > 99 ? "99+" : String.valueOf(unread));
            } else {
                model.addAttribute("unreadCount", 0L);
                model.addAttribute("unreadDisplay", "");
            }
        } else {
            model.addAttribute("unreadCount", 0L);
            model.addAttribute("unreadDisplay", "");
        }
    }
}
