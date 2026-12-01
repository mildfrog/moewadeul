package com.moewadeul.program.enrollment.infrastructure;

import java.time.Instant;
import org.springframework.stereotype.Repository;

// Spring Data 조각과 그 구현(*Impl)은 이름으로 역할이 드러나지 않는다. 둘 다 @Repository 를 붙여 계층 규칙이 infra 로 읽게 한다.
@Repository
interface ProgramSeatHolderCounter {

    long countSeatHolders(long programId, Instant now);
}
