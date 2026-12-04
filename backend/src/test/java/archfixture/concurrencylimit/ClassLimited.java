package archfixture.concurrencylimit;

import org.springframework.resilience.annotation.ConcurrencyLimit;

@ConcurrencyLimit(limitString = "3")
public class ClassLimited {

    @ConcurrencyLimit(limitString = "9")
    void call() {}
}
