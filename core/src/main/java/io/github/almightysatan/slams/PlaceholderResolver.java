/*
 * SLAMS - Simple Language And Message System
 * Copyright (C) 2023 Almighty-Satan, LeStegii
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301
 * USA
 */

package io.github.almightysatan.slams;

import io.github.almightysatan.slams.impl.TriFunction;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.*;

/**
 * Resolves {@link Placeholder Placeholders}.
 */
@FunctionalInterface
public interface PlaceholderResolver {

    /**
     * A {@link PlaceholderResolver} that always returns null (does not resolve any {@link Placeholder Placeholders}).
     */
    PlaceholderResolver EMPTY = key -> null;

    /**
     * Searches for a {@link Placeholder} with the given key. SLAMS may cache the resulting {@link Placeholder} if
     * possible.
     *
     * @param key the key
     * @return the placeholder or {@code null}
     */
    @Nullable Placeholder resolve(@NotNull String key);

    /**
     * Returns a {@link PlaceholderResolver} that always returns null (does not resolve any
     * {@link Placeholder Placeholders}).
     *
     * @return a {@link PlaceholderResolver} that always returns null
     */
    @Contract(pure = true)
    static @NotNull PlaceholderResolver empty() {
        return EMPTY;
    }

    /**
     * Returns a {@link PlaceholderResolver} that only resolves a single {@link Placeholder}.
     *
     * @param placeholder the {@link Placeholder}
     * @return a new {@link PlaceholderResolver}
     */
    static @NotNull PlaceholderResolver of(@NotNull Placeholder placeholder) {
        Objects.requireNonNull(placeholder);
        return key -> key.equals(placeholder.key()) ? placeholder : null;
    }

    /**
     * Returns a {@link PlaceholderResolver} that can resolve all the given {@link Placeholder Placeholders}.
     *
     * @param placeholders an array of {@link Placeholder Placeholders}
     * @return a new {@link PlaceholderResolver}
     */
    static @NotNull PlaceholderResolver of(@NotNull Placeholder @NotNull ... placeholders) {
        if (placeholders.length == 0)
            return empty();
        return builder().add(placeholders).build();
    }

    /**
     * Returns a {@link PlaceholderResolver} that will use the given {@link PlaceholderResolver PlaceholderResolvers} to
     * find a {@link Placeholder}. It can therefore resolve any {@link Placeholder} resolved by at least one of the
     * given {@link PlaceholderResolver PlaceholderResolvers}.
     *
     * @param placeholderResolvers an array of {@link PlaceholderResolver PlaceholderResolvers}
     * @return a new {@link PlaceholderResolver}
     */
    static @NotNull PlaceholderResolver of(@NotNull PlaceholderResolver @NotNull ... placeholderResolvers) {
        if (placeholderResolvers.length == 0)
            return empty();
        return key -> {
            for (PlaceholderResolver placeholderResolver : placeholderResolvers) {
                Placeholder placeholder = placeholderResolver.resolve(key);
                if (placeholder != null)
                    return placeholder;
            }
            return null;
        };
    }

    /**
     * Returns a {@link PlaceholderResolver} that will use the given {@link PlaceholderResolver PlaceholderResolvers} to
     * find a {@link Placeholder}. It can therefore resolve any {@link Placeholder} resolved by at least one of the
     * given {@link PlaceholderResolver PlaceholderResolvers}.
     *
     * @param placeholderResolvers a list of {@link PlaceholderResolver PlaceholderResolvers}
     * @return a new {@link PlaceholderResolver}
     */
    static @NotNull PlaceholderResolver of(@NotNull List<@NotNull PlaceholderResolver> placeholderResolvers) {
        return of(placeholderResolvers.toArray(new PlaceholderResolver[0]));
    }

    /**
     * Returns a {@link PlaceholderResolver} containing some built-in placeholders, including, but no limited to
     * <ul>
     *     <li>if_eq</li>
     *     <li>if_ne</li>
     *     <li>if_num_eq</li>
     *     <li>if_num_lt</li>
     *     <li>if_num_gt</li>
     *     <li>if_num_le</li>
     *     <li>if_num_ge</li>
     *     <li>add</li>
     *     <li>sub</li>
     *     <li>mul</li>
     *     <li>div</li>
     *     <li>sdf</li>
     * </ul>
     *
     * @return a new {@link PlaceholderResolver}
     */
    static @NotNull PlaceholderResolver builtInPlaceholders() {
        return builder().builtIn().build();
    }

    /**
     * Returns a new {@link Builder Builder}.
     *
     * @return a new {@link Builder Builder}
     */
    static @NotNull Builder builder() {
        return new Builder() {
            private final Map<String, Placeholder> placeholderMap = new HashMap<>();

            @Override
            public @NotNull PlaceholderResolver build() {
                return this.placeholderMap::get;
            }

            @Override
            public @NotNull Builder add(@NotNull Placeholder placeholder) {
                String key = Objects.requireNonNull(placeholder.key());
                this.placeholderMap.put(key, placeholder);
                return this;
            }
        };
    }

    /**
     * Used to build a {@link PlaceholderResolver}.
     */
    interface Builder {

        /**
         * Creates a new {@link PlaceholderResolver} from this {@link Builder}.
         *
         * @return a new {@link PlaceholderResolver}
         */
        @NotNull PlaceholderResolver build();

        /**
         * Adds a new {@link Placeholder}.
         *
         * @param placeholder the {@link Placeholder}
         * @return this {@link Builder}
         */
        @NotNull Builder add(@NotNull Placeholder placeholder);

        /**
         * Adds a new {@link Placeholder}.
         *
         * @param key           the placeholder's key
         * @param constexpr     {@code true} if this placeholder always returns the same value and does not depend on any context
         * @param valueFunction a function that evaluates this placeholder's value
         * @return this {@link Builder}
         */
        default @NotNull Builder add(@NotNull String key, boolean constexpr, @NotNull Placeholder.ValueFunction valueFunction) {
            return this.add(Placeholder.of(key, constexpr, valueFunction));
        }

        /**
         * Adds multiple {@link Placeholder Placeholders}.
         *
         * @param placeholders an array of {@link Placeholder Placeholders}
         * @return this {@link Builder}
         */
        default @NotNull Builder add(@NotNull Placeholder @NotNull ... placeholders) {
            for (Placeholder placeholder : placeholders)
                this.add(placeholder);
            return this;
        }

        /**
         * Adds multiple {@link Placeholder Placeholders}.
         *
         * @param placeholders a {@link Collection} of {@link Placeholder Placeholders}
         * @return this {@link Builder}
         */
        default @NotNull Builder add(@NotNull Collection<@NotNull Placeholder> placeholders) {
            for (Placeholder placeholder : placeholders)
                this.add(placeholder);
            return this;
        }

        /**
         * Adds a new placeholder. The context is ignored when evaluating its value.
         *
         * @param key           the placeholder's key
         * @param constexpr     {@code true} if this placeholder always returns the same value and does not depend on any context
         * @param valueFunction a function that evaluates this placeholder's value
         * @return this {@link Builder}
         */
        default @NotNull Builder withArgs(@NotNull String key, boolean constexpr, @NotNull Placeholder.ContextIndependentValueFunction valueFunction) {
            return this.add(Placeholder.withArgs(key, constexpr, valueFunction));
        }

        /**
         * Adds a new placeholder. The context is ignored when evaluating its value.
         *
         * @param key           the placeholder's key
         * @param valueFunction a function that evaluates this placeholder's value
         * @return this {@link Builder}
         */
        default @NotNull Builder withArgs(@NotNull String key, @NotNull Placeholder.ContextIndependentValueFunction valueFunction) {
            return this.add(Placeholder.withArgs(key, valueFunction));
        }

        /**
         * Adds a new placeholder. Arguments are ignored when evaluating its value.
         *
         * @param key           the placeholder's key
         * @param valueFunction a function that evaluates this placeholder's value
         * @return this {@link Builder}
         */
        default @NotNull Builder withContext(@NotNull String key, @NotNull Placeholder.ArgumentIndependentValueFunction valueFunction) {
            return this.add(Placeholder.withContext(key, valueFunction));
        }

        /**
         * Adds a new placeholder. Arguments and context are ignored when evaluating its value.
         *
         * @param key           the placeholder's key
         * @param valueFunction a function that evaluates this placeholder's value
         * @return this {@link Builder}
         */
        default @NotNull Builder variable(@NotNull String key, @NotNull Placeholder.ArgumentAndContextIndependentValueFunction valueFunction) {
            return this.add(Placeholder.variable(key, valueFunction));
        }

        /**
         * Adds a new placeholder with a constant value.
         *
         * @param key   the placeholder's key
         * @param value the value
         * @return this {@link Builder}
         */
        default @NotNull Builder constant(@NotNull String key, @NotNull Object value) {
            return this.add(Placeholder.constant(key, value));
        }

        /**
         * Adds a new {@link Placeholder}. If the context is not {@code null} and of the given type,
         * {@code contextValueFunction} will be used to evaluate the value. Otherwise {@code fallbackValueFunction} will be
         * used.
         *
         * @param key                   the placeholder's key
         * @param type                  class of the context type
         * @param contextValueFunction  a function that evaluates this placeholder's value
         * @param fallbackValueFunction a function that evaluates this placeholder's value
         * @param <T>                   the context type
         * @return this {@link Builder}
         */
        default <T> @NotNull Builder contextual(@NotNull String key, @NotNull Class<T> type, @NotNull Placeholder.ContextValueFunction<T> contextValueFunction, @NotNull Placeholder.ValueFunction fallbackValueFunction) {
            return this.add(Placeholder.contextual(key, type, contextValueFunction, fallbackValueFunction));
        }

        /**
         * Adds a new {@link Placeholder}. If the context is not {@code null} and of the given type,
         * {@code contextValueFunction} will be used to evaluate the value. Otherwise {@code fallbackValue} will be used.
         *
         * @param key                  the placeholder's key
         * @param type                 class of the context type
         * @param contextValueFunction a function that evaluates this placeholder's value
         * @param fallbackValue        the fallback value
         * @param <T>                  the context type
         * @return this {@link Builder}
         */
        default <T> @NotNull Builder contextual(@NotNull String key, @NotNull Class<T> type, @NotNull Placeholder.ContextValueFunction<T> contextValueFunction, @NotNull String fallbackValue) {
            return this.add(Placeholder.contextual(key, type, contextValueFunction, fallbackValue));
        }

        /**
         * Adds a new {@link Placeholder}. If the context is not {@code null} and of the given type,
         * {@code contextValueFunction} will be used to evaluate the value.
         *
         * @param key                  the placeholder's key
         * @param type                 class of the context type
         * @param contextValueFunction a function that evaluates this placeholder's value
         * @param <T>                  the context type
         * @return this {@link Builder}
         */
        default <T> @NotNull Builder contextual(@NotNull String key, @NotNull Class<T> type, @NotNull Placeholder.ContextValueFunction<T> contextValueFunction) {
            return this.add(Placeholder.contextual(key, type, contextValueFunction));
        }

        /**
         * Adds a new {@link Placeholder}. If the context is not {@code null} and of the given type,
         * {@code contextValueFunction} will be used to evaluate the value. Otherwise {@code fallbackValueFunction} will be
         * used. Possible arguments passed to the placeholder are ignored.
         *
         * @param key                   the placeholder's key
         * @param type                  class of the context type
         * @param contextValueFunction  a function that evaluates this placeholder's value
         * @param fallbackValueFunction a function that evaluates this placeholder's value
         * @param <T>                   the context type
         * @return this {@link Builder}
         */
        default <T> @NotNull Builder contextual(@NotNull String key, @NotNull Class<T> type, @NotNull Placeholder.ArgumentIndependentContextValueFunction<T> contextValueFunction, @NotNull Placeholder.ValueFunction fallbackValueFunction) {
            return this.add(Placeholder.contextual(key, type, contextValueFunction, fallbackValueFunction));
        }

        /**
         * Adds a new {@link Placeholder}. If the context is not {@code null} and of the given type,
         * {@code contextValueFunction} will be used to evaluate the value. Otherwise {@code fallbackValue} will be used.
         * Possible arguments passed to the placeholder are ignored.
         *
         * @param key                  the placeholder's key
         * @param type                 class of the context type
         * @param contextValueFunction a function that evaluates this placeholder's value
         * @param fallbackValue        the fallback value
         * @param <T>                  the context type
         * @return this {@link Builder}
         */
        default <T> @NotNull Builder contextual(@NotNull String key, @NotNull Class<T> type, @NotNull Placeholder.ArgumentIndependentContextValueFunction<T> contextValueFunction, @NotNull String fallbackValue) {
            return this.add(Placeholder.contextual(key, type, contextValueFunction, fallbackValue));
        }

        /**
         * Adds a new {@link Placeholder}. If the context is not {@code null} and of the given type,
         * {@code contextValueFunction} will be used to evaluate the value. Possible arguments passed to the placeholder are
         * ignored.
         *
         * @param key                  the placeholder's key
         * @param type                 class of the context type
         * @param contextValueFunction a function that evaluates this placeholder's value
         * @param <T>                  the context type
         * @return this {@link Builder}
         */
        default <T> @NotNull Builder contextual(@NotNull String key, @NotNull Class<T> type, @NotNull Placeholder.ArgumentIndependentContextValueFunction<T> contextValueFunction) {
            return this.add(Placeholder.contextual(key, type, contextValueFunction));
        }

        /**
         * Creates a new placeholder namespace. The prefix is added to all placeholders in the namespace. The conversion
         * is applied if the context is of the given type and the number of arguments is greater than or equal to the
         * required amount.
         *
         * @param prefix     the prefix
         * @param type       class of the current context
         * @param numArgs    the number of arguments
         * @param conversion a conversion to a new context
         * @param namespace  a {@link Consumer} that consumes a {@link Builder}. Calling {@link Builder#build()}
         *                   on this {@link Builder} results in a {@link UnsupportedOperationException}
         * @param <T>        the current context type
         * @param <U>        the component type
         * @return this {@link Builder}
         */
        default <T, U> @NotNull Builder namespace(@Nullable String prefix, @NotNull Class<T> type, int numArgs, @NotNull BiFunction<@NotNull T, @NotNull List<@NotNull Component<U>>, @NotNull ?> conversion, @NotNull Consumer<@NotNull Builder> namespace) {
            final Builder this0 = this;
            namespace.accept(new Builder() {
                @Override
                public @NotNull PlaceholderResolver build() {
                    throw new UnsupportedOperationException();
                }

                @SuppressWarnings("unchecked")
                @Override
                public @NotNull Builder add(@NotNull Placeholder placeholder) {
                    String key = prefix != null ? prefix + placeholder.key() : placeholder.key();
                    this0.add(new Placeholder() {
                        @Override
                        public @NotNull String key() {
                            return key;
                        }

                        @Override
                        public boolean constexpr() {
                            return false; // by definition namespaces are always dependent on context
                        }

                        @Override
                        public @NotNull <V> Component<V> value(@NotNull Object @NotNull [] contexts,
                                @Unmodifiable @NotNull List<@NotNull Argument<V>> arguments, Component.@NotNull ValueFactory<V> factory) {
                            if (arguments.size() >= numArgs)
                                for (Object context : contexts)
                                    if (type.isAssignableFrom(context.getClass()))
                                        return placeholder.value(new Object[]{conversion.apply((T) context, (List<Component<U>>) (Object) arguments)}, arguments.subList(numArgs, arguments.size()), factory);
                            return placeholder.value(new Object[0], arguments, factory);
                        }

                        @Override
                        public @Nullable <V> Placeholder.ProcessedPlaceholder<V> processArguments(@Unmodifiable @NotNull List<@Nullable Argument<V>> arguments, @NotNull Component.ValueFactory<V> factory) {
                            ProcessedPlaceholder<V> resolved = placeholder.processArguments(arguments.subList(numArgs, arguments.size()), factory);
                            if (resolved == null)
                                return null;
                            return ((contexts, arguments0, factory0) ->
                                    resolved.value(new Object[]{conversion.apply((T) contexts, (List<Component<U>>) (Object) arguments0)}, arguments0.subList(numArgs, arguments0.size()), factory0));
                        }
                    });
                    return this;
                }
            });
            return this;
        }

        /**
         * Creates a new placeholder namespace. The prefix is added to all placeholders in the namespace. The conversion
         * is applied if the context is of the given type.
         *
         * @param prefix     the prefix
         * @param type       class of the current context
         * @param conversion a conversion to a new context
         * @param namespace  a {@link Consumer} that consumes a {@link Builder}. Calling {@link Builder#build()}
         *                   on this {@link Builder} results in a {@link UnsupportedOperationException}
         * @param <T>        the current context type
         * @return this {@link Builder}
         */
        default <T> @NotNull Builder namespace(@Nullable String prefix, @NotNull Class<T> type, @NotNull Function<@NotNull T, @NotNull ?> conversion, @NotNull Consumer<@NotNull Builder> namespace) {
            return namespace(prefix, type, 0, (context, arguments) -> conversion.apply(context), namespace);
        }

        /**
         * Adds a new {@link Placeholder}. If the predicate is {@code true} this placeholder will return the first
         * argument as its value, otherwise the second argument is returned. If the context is {@code null} or not
         * of the given type, {@code fallbackValueFunction} will be used instead.
         * Example format: {@code Hello <hasName:<name>:unknown user>!}
         *
         * @param key                   the placeholder's key
         * @param type                  class of the context type
         * @param predicate             takes in the current context and is used to check whether the first or
         *                              second argument should be returned as this placeholder's value
         * @param fallbackValueFunction a function that evaluates this placeholder's value
         * @param <T>                   the context type
         * @return this {@link Builder}
         */
        default <T> @NotNull Builder conditional(@NotNull String key, @NotNull Class<T> type, @NotNull Predicate<@NotNull T> predicate, @NotNull Placeholder.ValueFunction fallbackValueFunction) {
            return this.add(Placeholder.conditional(key, type, predicate, fallbackValueFunction));
        }

        /**
         * Adds a new {@link Placeholder}. If the predicate is {@code true} this placeholder will return the first
         * argument as its value, otherwise the second argument is returned. If the context is {@code null} or not
         * of the given type, {@code fallbackValue} will be used instead.
         * Example format: {@code Hello <hasName:<name>:unknown user>!}
         *
         * @param key           the placeholder's key
         * @param type          class of the context type
         * @param predicate     takes in the current context and is used to check whether the first or
         *                      second argument should be returned as this placeholder's value
         * @param fallbackValue the fallback value
         * @param <T>           the context type
         * @return this {@link Builder}
         */
        default <T> @NotNull Builder conditional(@NotNull String key, @NotNull Class<T> type, @NotNull Predicate<@NotNull T> predicate, @NotNull String fallbackValue) {
            return this.add(Placeholder.conditional(key, type, predicate, fallbackValue));
        }

        /**
         * Adds a new {@link Placeholder}. If the predicate is {@code true} this placeholder will return the first
         * argument as its value, otherwise the second argument is returned.
         * Example format: {@code Hello <hasName:<name>:unknown user>!}
         *
         * @param key       the placeholder's key
         * @param type      class of the context type
         * @param predicate takes in the current context and is used to check whether the first or
         *                  second argument should be returned as this placeholder's value
         * @param <T>       the context type
         * @return this {@link Builder}
         */
        default <T> @NotNull Builder conditional(@NotNull String key, @NotNull Class<T> type, @NotNull Predicate<@NotNull T> predicate) {
            return this.add(Placeholder.conditional(key, type, predicate));
        }

        /**
         * Adds a new {@link Placeholder}. If the supplier is {@code true} this placeholder will return the first
         * argument as its value, otherwise the second argument is returned.
         * Example format: {@code Hello <hasName:<name>:unknown user>!}
         *
         * @param key      the placeholder's key
         * @param supplier used to check whether the first or second argument should be returned as this
         *                 placeholder's value
         * @return this {@link Builder}
         */
        default @NotNull Builder conditional(@NotNull String key, @NotNull BooleanSupplier supplier) {
            return this.add(Placeholder.conditional(key, supplier));
        }

        /**
         * Adds built-in placeholders, including, but no limited to
         * <ul>
         *     <li>if_eq</li>
         *     <li>if_ne</li>
         *     <li>if_num_eq</li>
         *     <li>if_num_ne</li>
         *     <li>if_num_lt</li>
         *     <li>if_num_gt</li>
         *     <li>if_num_le</li>
         *     <li>if_num_ge</li>
         *     <li>add</li>
         *     <li>sub</li>
         *     <li>mul</li>
         *     <li>div</li>
         *     <li>sdf</li>
         *     <li>rep</li>
         *     <li>trunc_l</li>
         *     <li>trunc_r</li>
         *     <li>just_l</li>
         *     <li>just_r</li>
         * </ul>
         *
         * @return this {@link Builder}
         */
        default @NotNull Builder builtIn() {
            abstract class BuiltInPlaceholder implements Placeholder {

                private final String key;

                private BuiltInPlaceholder(String key) {
                    this.key = key;
                }

                @Override
                public @NotNull String key() {
                    return this.key;
                }

                @Override
                public boolean constexpr() {
                    return true;
                }
            }

            BiFunction<String, BiFunction<BigDecimal, BigDecimal, Boolean>, Placeholder> numberComparison = (key, fun) ->
                    new BuiltInPlaceholder(key) {
                        @Override
                        public @NotNull <T> Component<T> value(@NotNull Object @NotNull [] contexts,
                                @Unmodifiable @NotNull List<@NotNull Argument<T>> arguments, Component.@NotNull ValueFactory<T> factory) {
                            if (arguments.size() != 3 && arguments.size() != 4)
                                return factory.component(INVALID_ARGUMENTS);
                            try {
                                if (fun.apply(new BigDecimal(arguments.get(0).stringValue()), new BigDecimal(arguments.get(1).stringValue())))
                                    return arguments.get(2);
                                return arguments.size() > 3 ? arguments.get(3) : factory.component("");
                            } catch (NumberFormatException e) {
                                return factory.component(INVALID_ARGUMENTS);
                            }
                        }

                        @Override
                        public <T> @NotNull ProcessedPlaceholder<T> processArguments(@Unmodifiable @NotNull List<@Nullable Argument<T>> arguments,
                                @NotNull Component.ValueFactory<T> factory) {
                            if (arguments.size() != 3 && arguments.size() != 4)
                                return factory.processedPlaceholder(INVALID_ARGUMENTS);

                            try {
                                BigDecimal arg0 = arguments.get(0) != null ? new BigDecimal(arguments.get(0).stringValue()) : null;
                                BigDecimal arg1 = arguments.get(1) != null ? new BigDecimal(arguments.get(1).stringValue()) : null;

                                return (contexts0, arguments0, factory0) -> {
                                    try {
                                        BigDecimal a0 = arg0 != null ? arg0 : new BigDecimal(arguments0.get(0).stringValue());
                                        BigDecimal a1 = arg1 != null ? arg1 : new BigDecimal(arguments0.get(1).stringValue());
                                        if (fun.apply(a0, a1))
                                            return arguments0.get(2);
                                        return arguments0.size() > 3 ? arguments0.get(3) : factory0.component("");
                                    } catch (NumberFormatException e) {
                                        return factory0.component(INVALID_ARGUMENTS);
                                    }
                                };
                            } catch(NumberFormatException e) {
                                return factory.processedPlaceholder(INVALID_ARGUMENTS);
                            }
                        }
                    };

            BiFunction<String, BiFunction<BigDecimal, BigDecimal, BigDecimal>, Placeholder> numberOperation = (key, fun) ->
                    new BuiltInPlaceholder(key) {
                        @Override
                        public @NotNull <T> Component<T> value(@NotNull Object @NotNull [] contexts, @Unmodifiable @NotNull List<@NotNull Argument<T>> arguments,
                                @NotNull Component.ValueFactory<T> factory) {
                            if (arguments.size() != 2)
                                return factory.component(INVALID_ARGUMENTS);
                            try {
                                return factory.component(fun.apply(new BigDecimal(arguments.get(0).stringValue()),
                                        new BigDecimal(arguments.get(1).stringValue())).toPlainString());
                            } catch (NumberFormatException e) {
                                return factory.component(Placeholder.INVALID_ARGUMENTS);
                            }
                        }

                        @Override
                        public <T> @NotNull ProcessedPlaceholder<T> processArguments(@Unmodifiable @NotNull List<@Nullable Argument<T>> arguments, @NotNull Component.ValueFactory<T> factory) {
                            if (arguments.size() != 2)
                                return factory.processedPlaceholder(INVALID_ARGUMENTS);

                            try {
                                BigDecimal arg0 = arguments.get(0) != null ? new BigDecimal(arguments.get(0).stringValue()) : null;
                                BigDecimal arg1 = arguments.get(1) != null ? new BigDecimal(arguments.get(1).stringValue()) : null;

                                return (contexts0, arguments0, factory0) -> {
                                    try {
                                        BigDecimal a0 = arg0 != null ? arg0 : new BigDecimal(arguments0.get(0).stringValue());
                                        BigDecimal a1 = arg1 != null ? arg1 : new BigDecimal(arguments0.get(1).stringValue());
                                        return factory.component(fun.apply(a0, a1).toPlainString());
                                    } catch (NumberFormatException e) {
                                        return factory0.component(INVALID_ARGUMENTS);
                                    }
                                };
                            } catch(NumberFormatException e) {
                                return factory.processedPlaceholder(INVALID_ARGUMENTS);
                            }
                        }
                    };

            BiFunction<String, BiFunction<Integer, String, String>, Placeholder> stringOp = (key, fun) ->
                    new BuiltInPlaceholder(key) {
                        @Override
                        public @NotNull <T> Component<T> value(@NotNull Object @NotNull [] contexts,
                                @Unmodifiable @NotNull List<@NotNull Argument<T>> arguments, Component.@NotNull ValueFactory<T> factory) {
                            if (arguments.size() != 2)
                                return factory.component(INVALID_ARGUMENTS);

                            try {
                                int a0 = Integer.parseInt(arguments.get(0).stringValue());
                                if (a0 <= 0)
                                    return factory.component(INVALID_ARGUMENTS);
                                return factory.component(fun.apply(a0, arguments.get(1).stringValue()));
                            } catch (NumberFormatException e) {
                                return factory.component(INVALID_ARGUMENTS);
                            }
                        }

                        @Override
                        public <T> @NotNull ProcessedPlaceholder<T> processArguments(@Unmodifiable @NotNull List<@Nullable Argument<T>> arguments, @NotNull Component.ValueFactory<T> factory) {
                            if (arguments.size() != 2)
                                return factory.processedPlaceholder(INVALID_ARGUMENTS);

                            try {
                                Integer arg0 = arguments.get(0) != null ? Integer.parseInt(arguments.get(0).stringValue()) : null;

                                return (contexts0, arguments0, factory0) -> {
                                    try {
                                        int a0 = arg0 != null ? arg0 : Integer.parseInt(arguments0.get(0).stringValue());
                                        String a1 = arguments0.get(1).stringValue();
                                        if (a0 <= 0)
                                            return factory.component(INVALID_ARGUMENTS);
                                        return factory.component(fun.apply(a0, a1));
                                    } catch (NumberFormatException e) {
                                        return factory0.component(INVALID_ARGUMENTS);
                                    }
                                };
                            } catch(NumberFormatException e) {
                                return factory.processedPlaceholder(INVALID_ARGUMENTS);
                            }
                        }
                    };

            BiFunction<String, TriFunction<Integer, String, String, String>, Placeholder> stringCharOp = (key, fun) ->
                    new BuiltInPlaceholder(key) {
                        @Override
                        public @NotNull <T> Component<T> value(@NotNull Object @NotNull [] contexts,
                                @Unmodifiable @NotNull List<@NotNull Argument<T>> arguments, Component.@NotNull ValueFactory<T> factory) {
                            if (arguments.size() != 3 || arguments.get(1).stringValue().length() != 1)
                                return factory.component(INVALID_ARGUMENTS);

                            try {
                                int a0 = Integer.parseInt(arguments.get(0).stringValue());
                                if (a0 <= 0)
                                    return factory.component(INVALID_ARGUMENTS);
                                return factory.component(fun.apply(a0,
                                        arguments.get(1).stringValue(), arguments.get(2).stringValue()));
                            } catch (NumberFormatException e) {
                                return factory.component(INVALID_ARGUMENTS);
                            }
                        }

                        @Override
                        public <T> @NotNull ProcessedPlaceholder<T> processArguments(@Unmodifiable @NotNull List<@Nullable Argument<T>> arguments, @NotNull Component.ValueFactory<T> factory) {
                            if (arguments.size() != 3 || (arguments.get(1) != null && arguments.get(1).stringValue().length() != 1))
                                return factory.processedPlaceholder(INVALID_ARGUMENTS);

                            try {
                                Integer arg0 = arguments.get(0) != null ? Integer.parseInt(arguments.get(0).stringValue()) : null;

                                return (contexts0, arguments0, factory0) -> {
                                    try {
                                        int a0 = arg0 != null ? arg0 : Integer.parseInt(arguments0.get(0).stringValue());
                                        String a1 = arguments0.get(1).stringValue();
                                        String a2 = arguments0.get(2).stringValue();
                                        if (a0 <= 0 || a1.length() != 1)
                                            return factory.component(INVALID_ARGUMENTS);
                                        return factory.component(fun.apply(a0, a1, a2));
                                    } catch (NumberFormatException e) {
                                        return factory0.component(INVALID_ARGUMENTS);
                                    }
                                };
                            } catch(NumberFormatException e) {
                                return factory.processedPlaceholder(INVALID_ARGUMENTS);
                            }
                        }
                    };

            this.add(Placeholder.comparison("if_eq", String::equals));
            this.add(Placeholder.comparison("if_ne", (arg0, arg1) -> !arg0.equals(arg1)));

            this.add(numberComparison.apply("if_num_eq", (arg0, arg1) -> arg0.compareTo(arg1) == 0));
            this.add(numberComparison.apply("if_num_ne", (arg0, arg1) -> arg0.compareTo(arg1) != 0));
            this.add(numberComparison.apply("if_num_lt", (arg0, arg1) -> arg0.compareTo(arg1) < 0));
            this.add(numberComparison.apply("if_num_gt", (arg0, arg1) -> arg0.compareTo(arg1) > 0));
            this.add(numberComparison.apply("if_num_le", (arg0, arg1) -> arg0.compareTo(arg1) <= 0));
            this.add(numberComparison.apply("if_num_ge", (arg0, arg1) -> arg0.compareTo(arg1) >= 0));

            this.add(numberOperation.apply("add", BigDecimal::add));
            this.add(numberOperation.apply("sub", BigDecimal::subtract));
            this.add(numberOperation.apply("mul", BigDecimal::multiply));
            this.add(numberOperation.apply("div", BigDecimal::divide));

            this.add(Placeholder.withArgs("sdf", args -> {
                if (args.size() != 1)
                    return Placeholder.INVALID_FORMAT;
                try {
                    return new SimpleDateFormat(args.get(0)).format(new Date());
                } catch (IllegalArgumentException e) {
                    return Placeholder.INVALID_FORMAT;
                }
            }));

            this.add(stringOp.apply("rep", (arg0, arg1) -> String.join("", Collections.nCopies(arg0, arg1))));
            this.add(stringOp.apply("trunc_l", (arg0, arg1) -> arg1.length() <= arg0 ? arg1 : arg1.substring(0, arg0)));
            this.add(stringOp.apply("trunc_r", (arg0, arg1) -> arg1.length() <= arg0 ? arg1 : arg1.substring(arg1.length() - arg0)));
            this.add(stringCharOp.apply("just_l", (arg0, arg1, arg2) ->
                    arg2 + String.join("", Collections.nCopies(Math.max(0, arg0 - arg2.length()), arg1))));
            this.add(stringCharOp.apply("just_r", (arg0, arg1, arg2) ->
                    String.join("", Collections.nCopies(Math.max(0, arg0 - arg2.length()), arg1)) + arg2));

            return this;
        }
    }
}
