package archfixture.beanname.second;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty("archfixture.second-reader")
public class SpotReader {}
