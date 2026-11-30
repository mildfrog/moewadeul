package com.moewadeul.notification.setting;

record NotificationSettingResponse(String type, boolean emailEnabled) {

    static NotificationSettingResponse from(NotificationSettingItem item) {
        return new NotificationSettingResponse(item.type(), item.emailEnabled());
    }
}
