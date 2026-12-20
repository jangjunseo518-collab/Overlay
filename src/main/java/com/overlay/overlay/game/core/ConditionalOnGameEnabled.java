package com.overlay.overlay.game.core;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/**
 * 체험하기(게임) 기능 스위치. game.enabled=true 일 때만 이 애노테이션이 붙은 빈이 등록된다.
 * 기본값은 꺼짐이다. 설정이 없으면 게임 관련 빈이 하나도 만들어지지 않는다.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@ConditionalOnProperty(name = "game.enabled", havingValue = "true")
public @interface ConditionalOnGameEnabled {

}