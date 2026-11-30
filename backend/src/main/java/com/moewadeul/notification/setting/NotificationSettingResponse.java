package com.moewadeul.notification.setting;

import com.moewadeul.notification.event.NotificationType;

record NotificationSettingResponse(NotificationType type, boolean emailEnabled) {

    static NotificationSettingResponse from(NotificationSettingItem item) {
        return new NotificationSettingResponse(NotificationType.valueOf(item.type()), item.emailEnabled());
    }
}
