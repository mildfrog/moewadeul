package archfixture.concurrency;

import com.moewadeul.common.testsupport.IntegrationTest;

@IntegrationTest
public class NewThreadProbe {

    void run() {
        new Thread(() -> {}).start();
    }
}
