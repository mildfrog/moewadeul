package com.moewadeul.common.module;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 기능 패키지 배치(C) 모듈에서 다른 모듈이 쓸 수 있는 최상위 클래스다. 아키텍처 규칙이 이 표시가 없는 클래스로의 모듈 간 의존을 막는다. */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.TYPE)
public @interface ModuleApi {}
