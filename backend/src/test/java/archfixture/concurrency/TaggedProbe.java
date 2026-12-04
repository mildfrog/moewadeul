package archfixture.concurrency;

import com.moewadeul.common.testsupport.IntegrationTest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Tag;

@IntegrationTest
@Tag("concurrency")
public class TaggedProbe {

    void run() {
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            executor.submit(() -> {});
        }
    }
}
