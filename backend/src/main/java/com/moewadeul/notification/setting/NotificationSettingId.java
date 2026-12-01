package com.moewadeul.notification.setting;

import java.io.Serializable;

record NotificationSettingId(long memberId, String type) implements Serializable {}
