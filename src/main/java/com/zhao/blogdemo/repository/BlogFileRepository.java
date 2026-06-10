package com.zhao.blogdemo.repository;

import com.zhao.blogdemo.entity.BlogFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BlogFileRepository extends JpaRepository<BlogFile, Long> {
    Page<BlogFile> findAllByOrderByCreateTimeDesc(Pageable pageable);
}
