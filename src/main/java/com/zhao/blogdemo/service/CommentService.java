package com.zhao.blogdemo.service;

import com.zhao.blogdemo.entity.Article;
import com.zhao.blogdemo.entity.Comment;
import com.zhao.blogdemo.entity.CommentStatus;
import com.zhao.blogdemo.repository.CommentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class CommentService {

    private final CommentRepository commentRepository;

    public CommentService(CommentRepository commentRepository) {
        this.commentRepository = commentRepository;
    }

    public Comment saveComment(Comment comment) {
        return commentRepository.save(comment);
    }

    public Optional<Comment> getCommentById(Long id) {
        return commentRepository.findById(id);
    }

    public List<Comment> getCommentsByArticle(Article article) {
        return commentRepository.findByArticleAndParentIsNullAndStatusOrderByCreateTimeDesc(article, CommentStatus.APPROVED);
    }

    public Page<Comment> getPendingComments(Pageable pageable) {
        return commentRepository.findByStatusOrderByCreateTimeDesc(CommentStatus.PENDING, pageable);
    }

    public Page<Comment> getAllComments(Pageable pageable) {
        return commentRepository.findAllByOrderByCreateTimeDesc(pageable);
    }

    public void approveComment(Long id) {
        Optional<Comment> comment = commentRepository.findById(id);
        comment.ifPresent(c -> {
            c.setStatus(CommentStatus.APPROVED);
            commentRepository.save(c);
        });
    }

    public void rejectComment(Long id) {
        Optional<Comment> comment = commentRepository.findById(id);
        comment.ifPresent(c -> {
            c.setStatus(CommentStatus.REJECTED);
            commentRepository.save(c);
        });
    }

    public void deleteComment(Long id) {
        commentRepository.deleteById(id);
    }

    public long countPendingComments() {
        return commentRepository.countByStatus(CommentStatus.PENDING);
    }
}
