@ApplicationModule(
        allowedDependencies = {
            "admin :: api",
            "basecamp :: api",
            "member :: api",
            "moderation :: api",
            "outbox :: api",
            "common"
        })
package com.moewadeul.trust;

import org.springframework.modulith.ApplicationModule;
