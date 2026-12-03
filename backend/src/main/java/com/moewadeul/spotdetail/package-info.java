@ApplicationModule(
        allowedDependencies = {
            "basecamp :: api",
            "content",
            "member :: api",
            "program",
            "publicdata",
            "spot :: api",
            "trip",
            "weather :: api",
            "common"
        })
package com.moewadeul.spotdetail;

import org.springframework.modulith.ApplicationModule;
