package com.moewadeul.notification.setting.domain;

import java.io.Serializable;

public record NotificationSettingId(long memberId, String type) implements Serializable {}
