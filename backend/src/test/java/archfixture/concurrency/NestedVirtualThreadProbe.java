package archfixture.concurrency;

import com.moewadeul.common.testsupport.IntegrationTest;

@IntegrationTest
public class NestedVirtualThreadProbe {

    class Scenario {

        void run() {
            Thread.ofVirtual().start(() -> {});
        }
    }
}
