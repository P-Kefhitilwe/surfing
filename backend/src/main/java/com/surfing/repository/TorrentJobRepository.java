package com.surfing.repository;

import com.surfing.entity.TorrentJob;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TorrentJobRepository extends JpaRepository<TorrentJob, String> {
    Page<TorrentJob> findAllByOrderByUpdatedAtDesc(Pageable pageable);
}