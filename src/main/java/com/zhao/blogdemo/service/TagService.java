package com.zhao.blogdemo.service;

import com.zhao.blogdemo.entity.Tag;
import com.zhao.blogdemo.repository.ArticleRepository;
import com.zhao.blogdemo.repository.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class TagService {

    private final TagRepository tagRepository;
    private final ArticleRepository articleRepository;

    public TagService(TagRepository tagRepository, ArticleRepository articleRepository) {
        this.tagRepository = tagRepository;
        this.articleRepository = articleRepository;
    }

    public Tag saveTag(Tag tag) {
        return tagRepository.save(tag);
    }

    public Optional<Tag> getTagById(Long id) {
        return tagRepository.findById(id);
    }

    public Optional<Tag> getTagBySlug(String slug) {
        return tagRepository.findBySlug(slug);
    }

    public Optional<Tag> getTagByName(String name) {
        return tagRepository.findByName(name);
    }

    public List<Tag> getAllTags() {
        return tagRepository.findAll();
    }

    public void deleteTag(Long id) {
        // 先找到关联这个标签的所有文章，解除关联
        var articles = articleRepository.findAll();
        for (var article : articles) {
            article.getTags().removeIf(tag -> tag.getId().equals(id));
            articleRepository.save(article);
        }
        // 然后删除标签
        tagRepository.deleteById(id);
    }

    public boolean existsBySlug(String slug) {
        return tagRepository.existsBySlug(slug);
    }

    public boolean existsByName(String name) {
        return tagRepository.existsByName(name);
    }
}
