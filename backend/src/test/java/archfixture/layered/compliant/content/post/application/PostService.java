package archfixture.layered.compliant.content.post.application;

import archfixture.layered.compliant.idempotency.execution.domain.IdempotencyKeys;
import archfixture.layered.compliant.spot.place.application.SpotLookupService;

class PostService {

    PostService(IdempotencyKeys keys, SpotLookupService spots) {}
}
