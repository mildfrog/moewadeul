package com.moewadeul.notification.setting.infrastructure;

import com.moewadeul.notification.setting.domain.NotificationSetting;
import com.moewadeul.notification.setting.domain.NotificationSettingId;
import com.moewadeul.notification.setting.domain.NotificationSettingRepository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface NotificationSettingJpaRepository
        extends JpaRepository<NotificationSetting, NotificationSettingId>, NotificationSettingRepository {

    @Override
    List<NotificationSetting> findByMemberId(long memberId);

    @Override
    void deleteAll(Iterable<? extends NotificationSetting> settings);

    @Override
    <S extends NotificationSetting> List<S> saveAll(Iterable<S> settings);
}
