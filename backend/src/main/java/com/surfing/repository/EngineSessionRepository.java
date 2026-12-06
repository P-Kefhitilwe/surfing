package com.surfing.repository;

import com.surfing.entity.EngineSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EngineSessionRepository extends JpaRepository<EngineSession, String> {
}