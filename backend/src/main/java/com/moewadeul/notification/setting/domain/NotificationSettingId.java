package com.moewadeul.notification.setting.domain;

import java.io.Serializable;

record NotificationSettingId(long memberId, String type) implements Serializable {}
