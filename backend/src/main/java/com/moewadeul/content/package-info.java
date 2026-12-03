@ApplicationModule(
        allowedDependencies = {
            "admin :: api",
            "idempotency :: api",
            "member :: api",
            "moderation :: api",
            "outbox :: api",
            "spot :: api",
            "common"
        })
package com.moewadeul.content;

import org.springframework.modulith.ApplicationModule;
