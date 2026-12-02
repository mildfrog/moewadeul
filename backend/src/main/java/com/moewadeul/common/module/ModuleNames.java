package com.moewadeul.common.module;

import org.springframework.util.ClassUtils;

public final class ModuleNames {

    private static final String ROOT_PACKAGE = "com.moewadeul";

    private ModuleNames() {}

    /** {@code com.moewadeul.<모듈>.…} 에서 {@code <모듈>} 을 돌려준다. CGLIB 프록시 클래스면 원래 클래스로 본다. */
    public static String of(Class<?> type) {
        return of(ROOT_PACKAGE, ClassUtils.getUserClass(type).getPackageName());
    }

    public static String of(String rootPackage, String packageName) {
        String prefix = rootPackage + ".";
        if (!packageName.startsWith(prefix)) {
            throw new IllegalArgumentException(packageName + " 은(는) " + rootPackage + " 아래 패키지가 아니다");
        }
        String rest = packageName.substring(prefix.length());
        int dot = rest.indexOf('.');
        return dot < 0 ? rest : rest.substring(0, dot);
    }
}
