package com.surfing.repository;

import com.surfing.entity.TorrentFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface TorrentFileRepository extends JpaRepository<TorrentFile, String> {
    List<TorrentFile> findByJobId(String jobId);
}