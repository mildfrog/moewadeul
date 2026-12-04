package com.moewadeul.common.transaction;

import org.springframework.boot.transaction.autoconfigure.TransactionManagerCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;

@Configuration(proxyBeanMethods = false)
class TransactionConfig {

    // 바깥 트랜잭션에 합류할 때 Spring은 기본으로 격리 수준과 읽기 전용 지정을 조용히 무시한다. 어긋나면 거부하게 한다.
    @Bean
    TransactionManagerCustomizer<AbstractPlatformTransactionManager> validateExistingTransaction() {
        return transactionManager -> transactionManager.setValidateExistingTransaction(true);
    }
}
