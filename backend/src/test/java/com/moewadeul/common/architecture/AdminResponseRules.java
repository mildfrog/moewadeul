package com.moewadeul.common.architecture;

import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaGenericArrayType;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.domain.JavaParameterizedType;
import com.tngtech.archunit.core.domain.JavaType;
import com.tngtech.archunit.core.domain.JavaTypeVariable;
import com.tngtech.archunit.core.domain.JavaWildcardType;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.springframework.http.HttpEntity;

/**
 * 관리자 응답이 회원의 이메일·연락 수단을 담지 않는지 본다. 응답 타입에서 필드를 알 수 없으면 통과시키지 않고 위반으로 센다.
 * 필드를 알 수 없는 경우를 예외 표로만 넘긴다.
 */
final class AdminResponseRules {

    private static final String REQUEST_MAPPING = "org.springframework.web.bind.annotation.RequestMapping";
    private static final String ADMIN_API_PREFIX = "/api/admin";
    private static final Set<String> PERSONAL_CONTACT_NAME_TOKENS =
            Set.of("email", "emails", "phone", "phones", "contact", "contacts", "ci", "cis");
    private static final List<Class<?>> CONTAINER_TYPES =
            List.of(Collection.class, Map.class, Optional.class, HttpEntity.class);

    private AdminResponseRules() {}

    static ArchCondition<JavaClass> exposeNoPersonalContact(
            Predicate<JavaClass> isProjectType, Map<String, String> exemptions) {
        return new ExposeNoPersonalContact(isProjectType, exemptions);
    }

    static boolean isPersonalContactName(String fieldName) {
        return Stream.of(fieldName.split("_|(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])"))
                .map(token -> token.toLowerCase(Locale.ROOT))
                .anyMatch(PERSONAL_CONTACT_NAME_TOKENS::contains);
    }

    private static final class ExposeNoPersonalContact extends ArchCondition<JavaClass> {

        private final Predicate<JavaClass> isProjectType;
        private final Map<String, String> exemptions;
        private final Set<String> usedExemptions = new HashSet<>();

        ExposeNoPersonalContact(Predicate<JavaClass> isProjectType, Map<String, String> exemptions) {
            super("expose no email, phone, contact or ci field in /api/admin responses");
            this.isProjectType = isProjectType;
            this.exemptions = exemptions;
        }

        @Override
        public void check(JavaClass controller, ConditionEvents events) {
            List<String> classPaths = requestPaths(controller.tryGetAnnotationOfType(REQUEST_MAPPING));
            for (JavaMethod method : controller.getMethods()) {
                List<String> methodPaths = method.getAnnotations().stream()
                        .filter(annotation -> annotation.getRawType().getName().equals(REQUEST_MAPPING)
                                || annotation.getRawType().isMetaAnnotatedWith(REQUEST_MAPPING))
                        .findFirst()
                        .map(annotation -> requestPaths(Optional.of(annotation)))
                        .orElse(null);
                if (methodPaths != null && isAdminPath(classPaths, methodPaths)) {
                    new Walk(method, events).type(method.getReturnType(), method, Set.of());
                }
            }
        }

        @Override
        public void finish(ConditionEvents events) {
            for (String key : new TreeSet<>(exemptions.keySet())) {
                if (!usedExemptions.contains(key)) {
                    events.add(SimpleConditionEvent.violated(
                            key, "예외 표의 " + key + " 는 더 이상 필드를 알 수 없는 응답 타입에 해당하지 않으니 표에서 지운다"));
                }
            }
        }

        private final class Walk {

            private final JavaMethod handler;
            private final ConditionEvents events;
            private final Set<JavaClass> expanded = new HashSet<>();

            Walk(JavaMethod handler, ConditionEvents events) {
                this.handler = handler;
                this.events = events;
            }

            /**
             * owner 는 지금 보는 타입을 들고 있는 필드나 핸들러다. boundOwners 는 사용처에서 타입 인자를 이미 따라가고 있는 제네릭 클래스다.
             */
            void type(JavaType type, Object owner, Set<JavaClass> boundOwners) {
                if (type instanceof JavaClass javaClass) {
                    rawClass(javaClass, owner);
                } else if (type instanceof JavaParameterizedType parameterized) {
                    JavaClass raw = parameterized.toErasure();
                    for (JavaType argument : parameterized.getActualTypeArguments()) {
                        type(argument, owner, boundOwners);
                    }
                    Set<JavaClass> bound = new HashSet<>(boundOwners);
                    bound.add(raw);
                    if (isProjectType.test(raw)) {
                        expand(raw, owner, bound);
                    } else if (!isContainer(raw)) {
                        opaque(owner, raw.getSimpleName());
                    }
                } else if (type instanceof JavaGenericArrayType array) {
                    type(array.getComponentType(), owner, boundOwners);
                } else if (type instanceof JavaWildcardType wildcard) {
                    if (wildcard.getUpperBounds().isEmpty()) {
                        opaque(owner, "?");
                    }
                    for (JavaType bound : wildcard.getUpperBounds()) {
                        type(bound, owner, boundOwners);
                    }
                } else if (type instanceof JavaTypeVariable<?> variable) {
                    if (!boundOwners.contains(variable.getOwner())) {
                        opaque(owner, variable.getName());
                    }
                }
            }

            private void rawClass(JavaClass javaClass, Object owner) {
                if (javaClass.isArray()) {
                    type(javaClass.getBaseComponentType(), owner, Set.of());
                } else if (javaClass.isPrimitive() || javaClass.isEnum() || isValueType(javaClass)) {
                    return;
                } else if (javaClass.isEquivalentTo(Object.class)) {
                    opaque(owner, "Object");
                } else if (!javaClass.getTypeParameters().isEmpty()) {
                    opaque(owner, javaClass.getSimpleName() + "(raw)");
                } else if (isProjectType.test(javaClass)) {
                    expand(javaClass, owner, Set.of());
                } else {
                    opaque(owner, javaClass.getSimpleName());
                }
            }

            private void expand(JavaClass javaClass, Object owner, Set<JavaClass> boundOwners) {
                if (javaClass.isEnum() || !expanded.add(javaClass)) {
                    return;
                }
                for (JavaField field : javaClass.getAllFields()) {
                    if (field.getModifiers().contains(JavaModifier.STATIC)) {
                        continue;
                    }
                    if (isPersonalContactName(field.getName())) {
                        events.add(SimpleConditionEvent.violated(
                                field,
                                "관리자 응답에 회원 연락 정보로 보이는 필드가 있다: " + field.getFullName() + " (응답을 돌려주는 곳: "
                                        + handler.getFullName() + ")"));
                    }
                    type(field.getType(), field, boundOwners);
                }
                Set<JavaClass> subclasses = javaClass.getAllSubclasses();
                if (subclasses.isEmpty()
                        && (javaClass.isInterface() || javaClass.getModifiers().contains(JavaModifier.ABSTRACT))) {
                    opaque(owner, javaClass.getSimpleName() + "(하위 타입 없음)");
                }
                for (JavaClass subclass : subclasses) {
                    expand(subclass, owner, boundOwners);
                }
            }

            private void opaque(Object owner, String typeName) {
                String key = owner instanceof JavaField field ? field.getFullName() : handler.getFullName();
                if (exemptions.containsKey(key)) {
                    usedExemptions.add(key);
                    return;
                }
                events.add(SimpleConditionEvent.violated(
                        owner,
                        "관리자 응답 타입의 필드를 알 수 없어 개인 연락 정보가 없는지 확인하지 못한다: " + typeName + " (" + key + ", 응답을 돌려주는 곳: "
                                + handler.getFullName() + ")"));
            }
        }
    }

    private static boolean isContainer(JavaClass javaClass) {
        return CONTAINER_TYPES.stream().anyMatch(javaClass::isAssignableTo);
    }

    private static boolean isValueType(JavaClass javaClass) {
        return javaClass.isEquivalentTo(String.class)
                || javaClass.isAssignableTo(Number.class)
                || javaClass.isEquivalentTo(Boolean.class)
                || javaClass.isEquivalentTo(Character.class)
                || javaClass.isEquivalentTo(Void.class)
                || javaClass.isEquivalentTo(java.util.UUID.class)
                || javaClass.getPackageName().equals("java.time");
    }

    private static List<String> requestPaths(Optional<? extends JavaAnnotation<?>> mapping) {
        List<String> paths = mapping.stream()
                .flatMap(annotation -> Stream.of("value", "path").map(annotation::get))
                .flatMap(Optional::stream)
                .flatMap(value -> value instanceof Object[] array ? Stream.of(array) : Stream.of(value))
                .map(String::valueOf)
                .toList();
        return paths.isEmpty() ? List.of("") : paths;
    }

    private static boolean isAdminPath(List<String> classPaths, List<String> methodPaths) {
        return classPaths.stream()
                .anyMatch(classPath -> methodPaths.stream().anyMatch(methodPath -> {
                    String path = ("/" + classPath + "/" + methodPath).replaceAll("/+", "/");
                    return path.equals(ADMIN_API_PREFIX) || path.startsWith(ADMIN_API_PREFIX + "/");
                }));
    }
}
