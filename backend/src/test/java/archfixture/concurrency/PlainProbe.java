package archfixture.concurrency;

import java.util.concurrent.CountDownLatch;

public class PlainProbe {

    void run() throws InterruptedException {
        new CountDownLatch(1).await();
    }
}
