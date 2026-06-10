package com.zhao.blogdemo.controller.admin;

import com.zhao.blogdemo.entity.Article;
import com.zhao.blogdemo.entity.ArticleStatus;
import com.zhao.blogdemo.entity.Category;
import com.zhao.blogdemo.entity.Comment;
import com.zhao.blogdemo.entity.Tag;
import com.zhao.blogdemo.service.ArticleService;
import com.zhao.blogdemo.service.CategoryService;
import com.zhao.blogdemo.service.CommentService;
import com.zhao.blogdemo.service.TagService;
import com.zhao.blogdemo.service.UserService;
import com.zhao.blogdemo.util.SlugUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final ArticleService articleService;
    private final CategoryService categoryService;
    private final TagService tagService;
    private final CommentService commentService;
    private final UserService userService;
    private final SlugUtil slugUtil;

    public AdminController(ArticleService articleService, CategoryService categoryService,
                          TagService tagService, CommentService commentService,
                          UserService userService, SlugUtil slugUtil) {
        this.articleService = articleService;
        this.categoryService = categoryService;
        this.tagService = tagService;
        this.commentService = commentService;
        this.userService = userService;
        this.slugUtil = slugUtil;
    }

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model) {
        model.addAttribute("totalArticles", articleService.getAllArticles(PageRequest.of(0, 1)).getTotalElements());
        model.addAttribute("pendingComments", commentService.countPendingComments());
        model.addAttribute("recentArticles", articleService.getRecentArticles());
        model.addAttribute("pendingCommentsList", commentService.getPendingComments(PageRequest.of(0, 5)));
        
        return "admin/dashboard";
    }

    @GetMapping("/articles")
    public String articles(@RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "10") int size,
                          Model model) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Article> articles = articleService.getAllArticles(pageable);
        model.addAttribute("articles", articles);
        return "admin/articles/list";
    }

    @GetMapping("/articles/new")
    public String newArticleForm(Model model) {
        model.addAttribute("article", null);
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("tags", tagService.getAllTags());
        return "admin/articles/form";
    }

    @GetMapping("/articles/edit/{id}")
    public String editArticleForm(@PathVariable Long id, Model model) {
        return articleService.getArticleById(id)
                .map(article -> {
                    model.addAttribute("article", article);
                    model.addAttribute("categories", categoryService.getAllCategories());
                    model.addAttribute("tags", tagService.getAllTags());
                    return "admin/articles/form";
                })
                .orElse("redirect:/admin/articles");
    }

    @PostMapping("/articles/save")
    public String saveArticle(@RequestParam(required = false) Long id,
                               @RequestParam String title,
                               @RequestParam(required = false) String slug,
                               @RequestParam(required = false) String summary,
                               @RequestParam String content,
                               @RequestParam(required = false) Long categoryId,
                               @RequestParam(required = false) List<Long> tagIds,
                               @RequestParam String status,
                               @RequestParam(required = false) Boolean isTop,
                               @RequestParam(required = false) Boolean allowComment,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        try {
            Article article;
            if (id != null) {
                article = articleService.getArticleById(id).orElse(new Article());
            } else {
                article = new Article();
            }
            
            article.setTitle(title);
            
            if (slug == null || slug.trim().isEmpty()) {
                article.setSlug(slugUtil.toSlug(title));
            } else {
                article.setSlug(slug);
            }
            
            article.setSummary(summary);
            article.setContent(content);
            
            if (categoryId != null) {
                categoryService.getCategoryById(categoryId).ifPresent(article::setCategory);
            } else {
                article.setCategory(null);
            }
            
            if (tagIds != null && !tagIds.isEmpty()) {
                List<Tag> selectedTags = new ArrayList<>();
                for (Long tagId : tagIds) {
                    tagService.getTagById(tagId).ifPresent(selectedTags::add);
                }
                article.setTags(selectedTags);
            } else {
                article.setTags(new ArrayList<>());
            }
            
            article.setStatus(ArticleStatus.valueOf(status));
            article.setIsTop(isTop != null && isTop);
            article.setAllowComment(allowComment != null && allowComment);
            
            if (article.getViewCount() == null) {
                article.setViewCount(0);
            }
            if (article.getLikeCount() == null) {
                article.setLikeCount(0);
            }
            
            if (userDetails != null && article.getAuthor() == null) {
                userService.getUserByUsername(userDetails.getUsername()).ifPresent(article::setAuthor);
            }
            
            if (article.getStatus() == ArticleStatus.PUBLISHED && article.getPublishTime() == null) {
                article.setPublishTime(LocalDateTime.now());
            }
            
            articleService.saveArticle(article);
            redirectAttributes.addFlashAttribute("success", "文章保存成功！");
            return "redirect:/admin/articles";
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "保存失败：" + e.getMessage());
            if (id != null) {
                return "redirect:/admin/articles/edit/" + id;
            } else {
                return "redirect:/admin/articles/new";
            }
        }
    }

    @GetMapping("/articles/delete/{id}")
    public String deleteArticle(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            articleService.deleteArticle(id);
            redirectAttributes.addFlashAttribute("success", "文章删除成功！");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "删除失败：" + e.getMessage());
        }
        return "redirect:/admin/articles";
    }

    @GetMapping("/comments")
    public String comments(@RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "10") int size,
                          Model model) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Comment> comments = commentService.getAllComments(pageable);
        model.addAttribute("comments", comments);
        return "admin/comments/list";
    }

    @GetMapping("/comments/approve/{id}")
    public String approveComment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        commentService.approveComment(id);
        redirectAttributes.addFlashAttribute("success", "评论已通过审核！");
        return "redirect:/admin";
    }

    @GetMapping("/comments/reject/{id}")
    public String rejectComment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        commentService.rejectComment(id);
        redirectAttributes.addFlashAttribute("success", "评论已拒绝！");
        return "redirect:/admin";
    }

    @GetMapping("/comments/delete/{id}")
    public String deleteComment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            commentService.deleteComment(id);
            redirectAttributes.addFlashAttribute("success", "评论已删除！");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "删除失败：" + e.getMessage());
        }
        return "redirect:/admin/comments";
    }

    @GetMapping("/categories")
    public String categories(Model model) {
        model.addAttribute("categories", categoryService.getAllCategories());
        return "admin/categories/list";
    }

    @GetMapping("/categories/new")
    public String newCategoryForm(Model model) {
        model.addAttribute("category", new Category());
        model.addAttribute("categories", categoryService.getAllCategories());
        return "admin/categories/form";
    }

    @GetMapping("/categories/edit/{id}")
    public String editCategoryForm(@PathVariable Long id, Model model) {
        return categoryService.getCategoryById(id)
                .map(category -> {
                    model.addAttribute("category", category);
                    model.addAttribute("categories", categoryService.getAllCategories());
                    return "admin/categories/form";
                })
                .orElse("redirect:/admin/categories");
    }

    @PostMapping("/categories")
    public String saveCategory(@RequestParam(required = false) Long id,
                               @RequestParam String name,
                               @RequestParam(required = false) String slug,
                               @RequestParam(required = false) String description,
                               @RequestParam(required = false) Long parentId,
                               @RequestParam(required = false) Integer sort,
                               RedirectAttributes redirectAttributes) {
        Category category = new Category();
        
        if (id != null) {
            category = categoryService.getCategoryById(id).orElse(category);
        }
        
        category.setName(name);
        
        if (slug == null || slug.isEmpty()) {
            category.setSlug(slugUtil.toSlug(name));
        } else {
            category.setSlug(slug);
        }
        
        if (description != null && !description.isEmpty()) {
            category.setDescription(description);
        }
        
        if (parentId != null) {
            categoryService.getCategoryById(parentId).ifPresent(category::setParent);
        }
        
        if (sort != null) {
            category.setSort(sort);
        } else {
            category.setSort(0);
        }
        
        if (category.getArticleCount() == null) {
            category.setArticleCount(0);
        }
        
        categoryService.saveCategory(category);
        redirectAttributes.addFlashAttribute("success", "分类保存成功！");
        return "redirect:/admin/categories";
    }

    @GetMapping("/categories/delete/{id}")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        categoryService.deleteCategory(id);
        redirectAttributes.addFlashAttribute("success", "分类删除成功！");
        return "redirect:/admin/categories";
    }

    @GetMapping("/tags")
    public String tags(Model model) {
        model.addAttribute("tags", tagService.getAllTags());
        return "admin/tags/list";
    }

    @GetMapping("/tags/new")
    public String newTagForm(Model model) {
        model.addAttribute("tag", new Tag());
        return "admin/tags/form";
    }

    @GetMapping("/tags/edit/{id}")
    public String editTagForm(@PathVariable Long id, Model model) {
        return tagService.getTagById(id)
                .map(tag -> {
                    model.addAttribute("tag", tag);
                    return "admin/tags/form";
                })
                .orElse("redirect:/admin/tags");
    }

    @PostMapping("/tags")
    public String saveTag(@ModelAttribute Tag tag, RedirectAttributes redirectAttributes) {
        if (tag.getSlug() == null || tag.getSlug().isEmpty()) {
            tag.setSlug(slugUtil.toSlug(tag.getName()));
        }
        if (tag.getArticleCount() == null) {
            tag.setArticleCount(0);
        }
        tagService.saveTag(tag);
        redirectAttributes.addFlashAttribute("success", "标签保存成功！");
        return "redirect:/admin/tags";
    }

    @GetMapping("/tags/delete/{id}")
    public String deleteTag(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        tagService.deleteTag(id);
        redirectAttributes.addFlashAttribute("success", "标签删除成功！");
        return "redirect:/admin/tags";
    }
}
