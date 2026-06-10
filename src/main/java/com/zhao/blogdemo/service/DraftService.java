package com.zhao.blogdemo.service;

import com.zhao.blogdemo.entity.*;
import com.zhao.blogdemo.repository.ArticleRepository;
import com.zhao.blogdemo.repository.CategoryRepository;
import com.zhao.blogdemo.repository.DraftRepository;
import com.zhao.blogdemo.repository.TagRepository;
import com.zhao.blogdemo.util.MarkdownUtil;
import com.zhao.blogdemo.util.SlugUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class DraftService {

    private final DraftRepository draftRepository;
    private final ArticleRepository articleRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;
    private final MarkdownUtil markdownUtil;
    private final SlugUtil slugUtil;

    public DraftService(DraftRepository draftRepository,
                       ArticleRepository articleRepository,
                       CategoryRepository categoryRepository,
                       TagRepository tagRepository,
                       MarkdownUtil markdownUtil,
                       SlugUtil slugUtil) {
        this.draftRepository = draftRepository;
        this.articleRepository = articleRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.markdownUtil = markdownUtil;
        this.slugUtil = slugUtil;
    }

    public Draft saveDraft(Draft draft) {
        if (draft.getSlug() == null || draft.getSlug().isBlank()) {
            draft.setSlug(slugUtil.toSlug(draft.getTitle()));
        }
        draft.setSlug(ensureUniqueSlug(draft.getSlug(), draft.getId()));
        if (draft.getContent() != null) {
            draft.setHtmlContent(markdownUtil.toHtml(draft.getContent()));
        }
        draft.setLastAutoSaveTime(LocalDateTime.now());
        return draftRepository.save(draft);
    }

    public Draft autoSaveDraft(Draft draft) {
        if (draft.getSlug() == null || draft.getSlug().isBlank()) {
            draft.setSlug(slugUtil.toSlug(draft.getTitle()));
        }
        draft.setSlug(ensureUniqueSlug(draft.getSlug(), draft.getId()));
        if (draft.getContent() != null) {
            draft.setHtmlContent(markdownUtil.toHtml(draft.getContent()));
        }
        draft.setLastAutoSaveTime(LocalDateTime.now());
        return draftRepository.save(draft);
    }

    public Optional<Draft> getDraftByIdAndAuthor(Long id, User author) {
        return draftRepository.findByIdAndAuthor(id, author);
    }

    public Optional<Draft> getDraftById(Long id) {
        return draftRepository.findById(id);
    }

    public Page<Draft> getUserDrafts(User author, Pageable pageable) {
        return draftRepository.findByAuthorOrderByUpdateTimeDesc(author, pageable);
    }

    public List<Draft> getAllUserDrafts(User author) {
        return draftRepository.findByAuthorOrderByUpdateTimeDesc(author);
    }

    public long countUserDrafts(User author) {
        return draftRepository.countByAuthor(author);
    }

    public void deleteDraft(User author, Long draftId) {
        Draft draft = draftRepository.findByIdAndAuthor(draftId, author)
                .orElseThrow(() -> new IllegalArgumentException("草稿不存在或无权操作"));
        draftRepository.delete(draft);
    }

    public void deleteDraftById(Long draftId) {
        draftRepository.deleteById(draftId);
    }

    /**
     * 从草稿发布为文章。如果草稿关联了已发布文章，则更新该文章；否则新建文章。
     */
    public Article publishDraft(User author, Long draftId) {
        Draft draft = draftRepository.findByIdAndAuthor(draftId, author)
                .orElseThrow(() -> new IllegalArgumentException("草稿不存在或无权操作"));

        Article article;
        if (draft.getLinkedArticleId() != null) {
            article = articleRepository.findById(draft.getLinkedArticleId())
                    .orElseThrow(() -> new IllegalArgumentException("关联的文章不存在"));
        } else {
            article = new Article();
            article.setAuthor(author);
            article.setViewCount(0);
            article.setLikeCount(0);
        }

        article.setTitle(draft.getTitle());
        article.setSlug(draft.getSlug());
        article.setContent(draft.getContent());
        article.setHtmlContent(markdownUtil.toHtml(draft.getContent()));
        article.setSummary(draft.getSummary());
        article.setCoverImage(draft.getCoverImage());
        article.setCategory(draft.getCategory());
        article.setTags(new ArrayList<>(draft.getTags()));
        article.setStatus(ArticleStatus.PUBLISHED);
        article.setIsTop(false);
        article.setAllowComment(true);
        if (article.getPublishTime() == null) {
            article.setPublishTime(LocalDateTime.now());
        }
        article.setUpdateTime(LocalDateTime.now());

        articleRepository.save(article);

        // 发布后删除草稿
        draftRepository.delete(draft);

        return article;
    }

    /**
     * 从已发布文章创建草稿（保留发布版本，草稿不覆盖）
     */
    public Draft createDraftFromArticle(User author, Long articleId) {
        Article article = articleRepository.findById(articleId)
                .orElseThrow(() -> new IllegalArgumentException("文章不存在"));

        // 检查是否已经存在关联草稿
        Optional<Draft> existingDraft = draftRepository.findByAuthorAndLinkedArticleId(author, articleId);
        if (existingDraft.isPresent()) {
            Draft draft = existingDraft.get();
            draft.setTitle(article.getTitle());
            draft.setSlug(article.getSlug());
            draft.setContent(article.getContent());
            draft.setHtmlContent(article.getHtmlContent());
            draft.setSummary(article.getSummary());
            draft.setCoverImage(article.getCoverImage());
            draft.setCategory(article.getCategory());
            draft.setTags(new ArrayList<>(article.getTags()));
            return draftRepository.save(draft);
        }

        Draft draft = new Draft();
        draft.setTitle(article.getTitle());
        draft.setSlug(article.getSlug());
        draft.setContent(article.getContent());
        draft.setHtmlContent(article.getHtmlContent());
        draft.setSummary(article.getSummary());
        draft.setCoverImage(article.getCoverImage());
        draft.setCategory(article.getCategory());
        draft.setTags(new ArrayList<>(article.getTags()));
        draft.setAuthor(author);
        draft.setLinkedArticleId(article.getId());

        return draftRepository.save(draft);
    }

    /**
     * 用户更新已发布的文章（不经过草稿，直接更新）
     */
    public Article updatePublishedArticle(User author, Long articleId, String title, String slug,
                                          String content, String summary, String coverImage,
                                          Long categoryId, List<Long> tagIds) {
        Article article = articleRepository.findById(articleId)
                .orElseThrow(() -> new IllegalArgumentException("文章不存在"));

        if (!article.getAuthor().getId().equals(author.getId())) {
            throw new IllegalArgumentException("无权编辑此文章");
        }

        article.setTitle(title);
        article.setSlug(slug != null && !slug.isBlank() ? slug : slugUtil.toSlug(title));
        article.setContent(content);
        article.setHtmlContent(markdownUtil.toHtml(content));
        article.setSummary(summary);
        article.setCoverImage(coverImage);

        if (categoryId != null) {
            categoryRepository.findById(categoryId).ifPresent(article::setCategory);
        } else {
            article.setCategory(null);
        }

        if (tagIds != null && !tagIds.isEmpty()) {
            article.setTags(tagRepository.findAllById(tagIds));
        } else {
            article.setTags(new ArrayList<>());
        }

        return articleRepository.save(article);
    }

    private String ensureUniqueSlug(String slugToCheck, Long excludeDraftId) {
        String baseSlug = slugToCheck;
        int counter = 1;
        String candidate = slugToCheck;
        while (true) {
            final String finalCandidate = candidate;
            // 检查草稿表中是否冲突
            boolean draftConflict = draftRepository.findAll().stream()
                    .anyMatch(d -> d.getSlug().equals(finalCandidate) && !d.getId().equals(excludeDraftId));
            // 检查文章表中是否冲突
            boolean articleConflict = articleRepository.existsBySlug(finalCandidate);
            if (!draftConflict && !articleConflict) {
                return candidate;
            }
            candidate = baseSlug + "-" + counter;
            counter++;
        }
    }
}
