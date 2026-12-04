package archfixture.concurrencylimit;

import org.springframework.resilience.annotation.ConcurrencyLimit;

public class MethodLimited {

    @ConcurrencyLimit(limitString = "2")
    void first() {}

    @ConcurrencyLimit(limitString = "5")
    void second() {}

    void unlimited() {}
}
