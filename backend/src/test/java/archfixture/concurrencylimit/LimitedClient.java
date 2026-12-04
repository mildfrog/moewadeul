package archfixture.concurrencylimit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.resilience.annotation.ConcurrencyLimit;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@ConcurrencyLimit(limitString = "4")
public @interface LimitedClient {}
