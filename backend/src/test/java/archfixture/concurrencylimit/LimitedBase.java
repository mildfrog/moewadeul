package archfixture.concurrencylimit;

import org.springframework.resilience.annotation.ConcurrencyLimit;

@ConcurrencyLimit(limitString = "6")
public abstract class LimitedBase {}
