package org.vivecraft.client_vr.extensions;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Mixins annotated with this class only apply if the
 * given OS_Arch is used.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface OsArchDependentMixin {
    /**
     * The OS_Arch that needs to be used to
     * load the mixin annotated with this Interface.
     *
     * @return The String OS_Arch.
     */
    String value();
}
