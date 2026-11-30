package com.moewadeul.notification.setting;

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
