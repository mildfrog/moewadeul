package archfixture.layered.violation.transactional.misplaced.common.storage;

import org.springframework.transaction.annotation.Transactional;

public class MediaUploadService {

    @Transactional
    public void upload() {}
}
