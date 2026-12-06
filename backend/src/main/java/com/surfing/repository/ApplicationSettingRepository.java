package com.surfing.repository;

import com.surfing.entity.ApplicationSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ApplicationSettingRepository extends JpaRepository<ApplicationSetting, String> {
    Optional<ApplicationSetting> findBySettingKey(String settingKey);
}