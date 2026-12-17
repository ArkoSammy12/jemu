package io.github.arkosammy12.jemu.app.util;

import java.util.Objects;
import java.util.Optional;

@FunctionalInterface
public interface ThrowableConsumer<T, E extends Throwable> {

    void acceptThrowing(T t) throws E;

    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    static <T, E extends Throwable> void ifPresentThrowing(Optional<T> optional, ThrowableConsumer<T, E> consumer) throws E {
        Objects.requireNonNull(optional);
        if (optional.isPresent()) {
            consumer.acceptThrowing(optional.get());
        }
    }

}
