package com.moewadeul.notification.setting.presentation;

import com.moewadeul.notification.event.domain.NotificationType;
import com.moewadeul.notification.setting.application.NotificationSettingItem;

record NotificationSettingResponse(NotificationType type, boolean emailEnabled) {

    static NotificationSettingResponse from(NotificationSettingItem item) {
        return new NotificationSettingResponse(NotificationType.valueOf(item.type()), item.emailEnabled());
    }
}
