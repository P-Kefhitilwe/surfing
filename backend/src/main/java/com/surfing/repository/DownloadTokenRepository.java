package com.surfing.repository;

import com.surfing.entity.DownloadToken;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DownloadTokenRepository extends JpaRepository<DownloadToken, String> {
    Optional<DownloadToken> findByTokenHashAndRevokedAtNull(String tokenHash);
}