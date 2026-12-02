package com.moewadeul.spot.park.application;

import com.moewadeul.spot.park.domain.BakjiRejudgeChunk;
import com.moewadeul.spot.park.infrastructure.ParkAreaJudgeMapper;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.util.function.BiConsumer;

public class ParkAreaJudgeFixture {

    private final ParkAreaJudgeService parkAreaJudgeService;
    private final ParkAreaJudgeMapper parkAreaJudgeMapper;
    private final Clock clock;

    ParkAreaJudgeFixture(
            ParkAreaJudgeService parkAreaJudgeService, ParkAreaJudgeMapper parkAreaJudgeMapper, Clock clock) {
        this.parkAreaJudgeService = parkAreaJudgeService;
        this.parkAreaJudgeMapper = parkAreaJudgeMapper;
        this.clock = clock;
    }

    public ParkAreaJudgeService callingBeforeEachChunk(BiConsumer<Long, Integer> beforeChunk) {
        return new ParkAreaJudgeService(parkAreaJudgeMapper, clock) {
            @Override
            public BakjiRejudgeChunk rejudgeBakjiChunk(long afterId, int limit, Instant now) {
                beforeChunk.accept(afterId, limit);
                return parkAreaJudgeService.rejudgeBakjiChunk(afterId, limit, now);
            }
        };
    }

    // 매퍼는 package-private 인터페이스라 다른 패키지의 프록시 처리기가 method.invoke 하면 IllegalAccessException 이 난다.
    public static Object runningAfterBakjiPointsRead(Object bean, Runnable afterRead) {
        if (!(bean instanceof ParkAreaJudgeMapper)) {
            return bean;
        }
        return Proxy.newProxyInstance(
                bean.getClass().getClassLoader(), new Class<?>[] {ParkAreaJudgeMapper.class}, (proxy, method, args) -> {
                    Object result;
                    try {
                        result = method.invoke(bean, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                    if (method.getName().equals("selectBakjiPoints")) {
                        afterRead.run();
                    }
                    return result;
                });
    }
}
