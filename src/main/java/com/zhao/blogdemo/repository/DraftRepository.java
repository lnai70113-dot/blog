package com.zhao.blogdemo.repository;

import com.zhao.blogdemo.entity.Draft;
import com.zhao.blogdemo.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DraftRepository extends JpaRepository<Draft, Long> {

    Page<Draft> findByAuthorOrderByUpdateTimeDesc(User author, Pageable pageable);

    List<Draft> findByAuthorOrderByUpdateTimeDesc(User author);

    Optional<Draft> findByIdAndAuthor(Long id, User author);

    long countByAuthor(User author);

    Optional<Draft> findByAuthorAndLinkedArticleId(User author, Long linkedArticleId);
}
