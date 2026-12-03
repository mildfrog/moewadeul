package com.moewadeul.notification.setting.infrastructure;

import com.moewadeul.notification.setting.domain.NotificationSetting;
import com.moewadeul.notification.setting.domain.NotificationSettingId;
import com.moewadeul.notification.setting.domain.NotificationSettingRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface NotificationSettingJpaRepository
        extends JpaRepository<NotificationSetting, NotificationSettingId>, NotificationSettingRepository {}
