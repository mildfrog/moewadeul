package com.moewadeul.notification.setting.domain;

import java.util.List;
import org.springframework.data.repository.Repository;

public interface NotificationSettingRepository extends Repository<NotificationSetting, NotificationSettingId> {

    List<NotificationSetting> findByMemberId(long memberId);

    void deleteAll(Iterable<? extends NotificationSetting> settings);

    <S extends NotificationSetting> List<S> saveAll(Iterable<S> settings);
}
