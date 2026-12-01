package com.moewadeul.member.verification.application;

import com.moewadeul.member.account.application.MemberSessionCleanup;
import com.moewadeul.member.account.application.MemberSessions;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * 세션 삭제를 가로채는 통합 테스트들이 같은 spy 묶음으로 스프링 컨텍스트 하나를 함께 쓴다(#839). 다른 패키지의 테스트는
 * package-private 인 UnverifiedMemberDeleter 를 필드로 둘 수 없어 묶음을 여기서 선언한다.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@MockitoSpyBean(types = {MemberSessions.class, MemberSessionCleanup.class, UnverifiedMemberDeleter.class})
public @interface SessionCleanupSpies {}
