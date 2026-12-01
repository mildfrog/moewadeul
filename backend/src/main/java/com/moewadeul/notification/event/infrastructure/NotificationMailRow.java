package com.moewadeul.notification.event.infrastructure;

import com.moewadeul.common.mail.MailMessage;

public record NotificationMailRow(
        long notificationId, String email, String title, String body, String link, boolean deliverable) {

    private static final String SUBJECT_PREFIX = "[뫼와들] ";
    private static final String LINK_LABEL = "자세히 보기: ";

    public MailMessage toMail(String baseUrl) {
        String text = link == null ? body : body + "\n\n" + LINK_LABEL + stripTrailingSlashes(baseUrl) + link;
        return new MailMessage(email, SUBJECT_PREFIX + title, text);
    }

    @Override
    public String toString() {
        return "NotificationMailRow[REDACTED]";
    }

    private static String stripTrailingSlashes(String url) {
        int end = url.length();
        while (end > 0 && url.charAt(end - 1) == '/') {
            end--;
        }
        return url.substring(0, end);
    }
}
