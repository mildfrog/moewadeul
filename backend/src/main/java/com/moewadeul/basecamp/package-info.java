@ApplicationModule(
        allowedDependencies = {"idempotency :: api", "member :: api", "outbox :: api", "spot :: api", "common"})
package com.moewadeul.basecamp;

import org.springframework.modulith.ApplicationModule;
