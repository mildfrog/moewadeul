package archfixture.concurrency;

import com.moewadeul.common.testsupport.IntegrationTest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@IntegrationTest
public class ExecutorProbe {

    void run() {
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            executor.submit(() -> {});
        }
    }
}
