@ApplicationModule(
        allowedDependencies = {
            "admin :: api",
            "idempotency :: api",
            "member :: api",
            "outbox :: api",
            "spot :: api",
            "trust :: api",
            "common"
        })
package com.moewadeul.program;

import org.springframework.modulith.ApplicationModule;
