package io.skilled.skilledit.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Injects the {@link AuthenticatedUser} making the request into a controller method parameter.
 * The resolver lives in identity-module; this annotation only marks the parameter.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CurrentUser {

    /**
     * When true (default), an anonymous request is rejected with 401. When false, the parameter is
     * {@code null} for anonymous requests (public endpoints that show more to some callers).
     */
    boolean required() default true;
}
