package com.zhao.blogdemo.controller;

import com.zhao.blogdemo.entity.*;
import com.zhao.blogdemo.service.*;
import com.zhao.blogdemo.util.SlugUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;

@Controller
public class UserPostController {

    private final ArticleService articleService;
    private final DraftService draftService;
    private final CategoryService categoryService;
    private final TagService tagService;
    private final UserService userService;
    private final NotificationService notificationService;
    private final SlugUtil slugUtil;

    public UserPostController(ArticleService articleService, DraftService draftService,
                              CategoryService categoryService, TagService tagService,
                              UserService userService, NotificationService notificationService,
                              SlugUtil slugUtil) {
        this.articleService = articleService;
        this.draftService = draftService;
        this.categoryService = categoryService;
        this.tagService = tagService;
        this.userService = userService;
        this.notificationService = notificationService;
        this.slugUtil = slugUtil;
    }

    // ==================== 我的帖子列表 ====================

    @GetMapping("/posts")
    public String myPosts(@AuthenticationPrincipal UserDetails userDetails,
                          @RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "10") int size,
                          Model model) {
        User user = getCurrentUser(userDetails);
        if (user == null) return "redirect:/login";

        Pageable pageable = PageRequest.of(page, size);
        Page<Article> articles = articleService.getUserArticles(user, pageable);
        long draftCount = draftService.countUserDrafts(user);

        model.addAttribute("articles", articles);
        model.addAttribute("draftCount", draftCount);
        addAuthInfo(model, userDetails);
        return "user/posts";
    }

    // ==================== 新建帖子（草稿编辑器） ====================

    @GetMapping("/posts/new")
    public String newPost(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = getCurrentUser(userDetails);
        if (user == null) return "redirect:/login";

        model.addAttribute("draft", null);
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("tags", tagService.getAllTags());
        model.addAttribute("editMode", "new");
        addAuthInfo(model, userDetails);
        return "user/editor";
    }

    @GetMapping("/posts/edit/{id}")
    public String editPost(@AuthenticationPrincipal UserDetails userDetails,
                           @PathVariable Long id, Model model) {
        User user = getCurrentUser(userDetails);
        if (user == null) return "redirect:/login";

        Article article = articleService.getUserArticleById(user, id)
                .orElse(null);
        if (article == null) return "redirect:/posts";

        model.addAttribute("article", article);
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("tags", tagService.getAllTags());
        model.addAttribute("editMode", "edit");
        addAuthInfo(model, userDetails);
        return "user/editor";
    }

    @PostMapping("/posts/save")
    public String savePost(@AuthenticationPrincipal UserDetails userDetails,
                           @RequestParam(required = false) Long id,
                           @RequestParam String title,
                           @RequestParam(required = false) String slug,
                           @RequestParam(required = false) String summary,
                           @RequestParam String content,
                           @RequestParam(required = false) Long categoryId,
                           @RequestParam(required = false) List<Long> tagIds,
                           @RequestParam String status,
                           RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(userDetails);
        if (user == null) return "redirect:/login";

        try {
            Article article = new Article();
            if (id != null) article.setId(id);
            article.setTitle(title);
            article.setSlug(slug != null && !slug.isBlank() ? slug : slugUtil.toSlug(title));
            if (summary == null || summary.isBlank()) {
                article.setSummary(content != null && content.length() > 200
                        ? content.substring(0, 200) : content);
            } else {
                article.setSummary(summary);
            }
            article.setContent(content);

            if (categoryId != null) {
                categoryService.getCategoryById(categoryId).ifPresent(article::setCategory);
            }

            if (tagIds != null && !tagIds.isEmpty()) {
                List<Tag> tags = tagService.getAllTags().stream()
                        .filter(t -> tagIds.contains(t.getId()))
                        .toList();
                article.setTags(new ArrayList<>(tags));
            }

            article.setStatus(ArticleStatus.valueOf(status));
            article.setAllowComment(true);

            articleService.saveUserArticle(user, article);
            redirectAttributes.addFlashAttribute("success",
                    ArticleStatus.PUBLISHED.name().equals(status) ? "文章发布成功！" : "草稿保存成功！");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "保存失败：" + e.getMessage());
        }

        return "redirect:/posts";
    }

    @PostMapping("/posts/delete/{id}")
    public String deletePost(@AuthenticationPrincipal UserDetails userDetails,
                             @PathVariable Long id, RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(userDetails);
        if (user == null) return "redirect:/login";

        try {
            articleService.deleteUserArticle(user, id);
            redirectAttributes.addFlashAttribute("success", "文章已删除");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "删除失败：" + e.getMessage());
        }
        return "redirect:/posts";
    }

    // ==================== 另存为草稿（从已发布文章） ====================

    @PostMapping("/posts/save-as-draft/{articleId}")
    public String saveAsDraftFromArticle(@AuthenticationPrincipal UserDetails userDetails,
                                          @PathVariable Long articleId,
                                          RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(userDetails);
        if (user == null) return "redirect:/login";

        try {
            draftService.createDraftFromArticle(user, articleId);
            redirectAttributes.addFlashAttribute("success", "已另存为草稿，原发布版本保持不变");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "保存草稿失败：" + e.getMessage());
        }
        return "redirect:/drafts";
    }

    // ==================== 草稿箱 ====================

    @GetMapping("/drafts")
    public String drafts(@AuthenticationPrincipal UserDetails userDetails,
                         @RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "10") int size,
                         Model model) {
        User user = getCurrentUser(userDetails);
        if (user == null) return "redirect:/login";

        Pageable pageable = PageRequest.of(page, size);
        Page<Draft> drafts = draftService.getUserDrafts(user, pageable);

        model.addAttribute("drafts", drafts);
        addAuthInfo(model, userDetails);
        return "user/drafts";
    }

    // ==================== 编辑草稿 ====================

    @GetMapping("/drafts/edit/{id}")
    public String editDraft(@AuthenticationPrincipal UserDetails userDetails,
                            @PathVariable Long id, Model model) {
        User user = getCurrentUser(userDetails);
        if (user == null) return "redirect:/login";

        Draft draft = draftService.getDraftByIdAndAuthor(id, user).orElse(null);
        if (draft == null) return "redirect:/drafts";

        model.addAttribute("draft", draft);
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("tags", tagService.getAllTags());
        model.addAttribute("editMode", "draft");
        addAuthInfo(model, userDetails);
        return "user/editor";
    }

    // ==================== 保存草稿（手动/自动） ====================

    @PostMapping("/drafts/save")
    public String saveDraft(@AuthenticationPrincipal UserDetails userDetails,
                            @RequestParam(required = false) Long draftId,
                            @RequestParam String title,
                            @RequestParam(required = false) String slug,
                            @RequestParam(required = false) String summary,
                            @RequestParam String content,
                            @RequestParam(required = false) Long categoryId,
                            @RequestParam(required = false) List<Long> tagIds,
                            RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(userDetails);
        if (user == null) return "redirect:/login";

        try {
            Draft draft;
            if (draftId != null) {
                draft = draftService.getDraftByIdAndAuthor(draftId, user)
                        .orElse(new Draft());
            } else {
                draft = new Draft();
            }

            draft.setTitle(title);
            draft.setSlug(slug != null && !slug.isBlank() ? slug : slugUtil.toSlug(title));
            if (summary == null || summary.isBlank()) {
                draft.setSummary(content != null && content.length() > 200
                        ? content.substring(0, 200) : content);
            } else {
                draft.setSummary(summary);
            }
            draft.setContent(content);
            draft.setAuthor(user);

            if (categoryId != null) {
                categoryService.getCategoryById(categoryId).ifPresent(draft::setCategory);
                } else {
                draft.setCategory(null);
            }

            if (tagIds != null && !tagIds.isEmpty()) {
                List<Tag> tags = tagService.getAllTags().stream()
                        .filter(t -> tagIds.contains(t.getId()))
                        .toList();
                draft.setTags(new ArrayList<>(tags));
            } else {
                draft.setTags(new ArrayList<>());
            }

            draftService.saveDraft(draft);
            redirectAttributes.addFlashAttribute("success", "草稿已保存");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "保存草稿失败：" + e.getMessage());
        }

        return "redirect:/drafts";
    }

    // ==================== 自动保存草稿（AJAX） ====================

    @PostMapping("/drafts/autosave")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> autoSaveDraft(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) Long draftId,
            @RequestParam String title,
            @RequestParam(required = false) String slug,
            @RequestParam(required = false) String summary,
            @RequestParam String content,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) List<Long> tagIds) {
        User user = getCurrentUser(userDetails);
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "未登录"));

        try {
            Draft draft;
            if (draftId != null) {
                draft = draftService.getDraftByIdAndAuthor(draftId, user).orElse(new Draft());
            } else {
                draft = new Draft();
            }

            draft.setTitle(title != null ? title : "未命名草稿");
            draft.setSlug(slug != null && !slug.isBlank() ? slug : slugUtil.toSlug(draft.getTitle()));
            if (summary == null || summary.isBlank()) {
                draft.setSummary(content != null && content.length() > 200
                        ? content.substring(0, 200) : content);
            } else {
                draft.setSummary(summary);
            }
            draft.setContent(content);
            draft.setAuthor(user);

            if (categoryId != null) {
                categoryService.getCategoryById(categoryId).ifPresent(draft::setCategory);
            }

            if (tagIds != null && !tagIds.isEmpty()) {
                List<Tag> tags = tagService.getAllTags().stream()
                        .filter(t -> tagIds.contains(t.getId()))
                        .toList();
                draft.setTags(new ArrayList<>(tags));
            }

            Draft saved = draftService.autoSaveDraft(draft);

            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("draftId", saved.getId());
            result.put("message", "自动保存成功 " + java.time.LocalTime.now().toString().substring(0, 8));
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.ok(error);
        }
    }

    // ==================== 发布草稿 ====================

    @PostMapping("/drafts/publish/{draftId}")
    public String publishDraft(@AuthenticationPrincipal UserDetails userDetails,
                                @PathVariable Long draftId,
                                RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(userDetails);
        if (user == null) return "redirect:/login";

        try {
            draftService.publishDraft(user, draftId);
            redirectAttributes.addFlashAttribute("success", "草稿发布成功！");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "发布失败：" + e.getMessage());
        }
        return "redirect:/drafts";
    }

    // ==================== 删除草稿 ====================

    @PostMapping("/drafts/delete/{draftId}")
    public String deleteDraft(@AuthenticationPrincipal UserDetails userDetails,
                               @PathVariable Long draftId,
                               RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(userDetails);
        if (user == null) return "redirect:/login";

        try {
            draftService.deleteDraft(user, draftId);
            redirectAttributes.addFlashAttribute("success", "草稿已删除");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "删除失败：" + e.getMessage());
        }
        return "redirect:/drafts";
    }

    // ==================== 预览草稿 ====================

    @GetMapping("/drafts/preview/{id}")
    public String previewDraft(@AuthenticationPrincipal UserDetails userDetails,
                               @PathVariable Long id, Model model) {
        User user = getCurrentUser(userDetails);
        if (user == null) return "redirect:/login";

        Draft draft = draftService.getDraftByIdAndAuthor(id, user).orElse(null);
        if (draft == null) return "redirect:/drafts";

        model.addAttribute("draft", draft);
        model.addAttribute("previewMode", true);
        addAuthInfo(model, userDetails);
        return "user/preview";
    }

    private User getCurrentUser(UserDetails userDetails) {
        if (userDetails == null) return null;
        return userService.getUserByUsername(userDetails.getUsername()).orElse(null);
    }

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
