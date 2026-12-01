package com.moewadeul.notification.setting;

import java.util.List;

interface NotificationSettingRepository {

    List<NotificationSetting> findByMemberId(long memberId);

    void deleteAll(Iterable<? extends NotificationSetting> settings);

    <S extends NotificationSetting> List<S> saveAll(Iterable<S> settings);
}
