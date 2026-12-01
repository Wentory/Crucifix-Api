package com.wentory.crucifix_api.internal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

/** Copy-on-write registry: registration order cannot affect equal-priority handler selection. */
public final class InteractionRegistry<C, R> {
    private record Entry<C, R>(String id, int priority, Predicate<C> matches, Function<C, R> handler) {}
    private volatile List<Entry<C, R>> entries = List.of();

    public synchronized void register(String id, int priority, Predicate<C> matches, Function<C, R> handler) {
        Objects.requireNonNull(id); Objects.requireNonNull(matches); Objects.requireNonNull(handler);
        if (entries.stream().anyMatch(entry -> entry.id().equals(id)))
            throw new IllegalArgumentException("Duplicate Crucifix interaction: " + id);
        var updated = new ArrayList<>(entries);
        updated.add(new Entry<>(id, priority, matches, handler));
        updated.sort(Comparator.<Entry<C, R>>comparingInt(Entry::priority).reversed().thenComparing(Entry::id));
        entries = List.copyOf(updated);
    }

    public R dispatch(C context, R pass, Predicate<R> handled) {
        for (var entry : entries) {
            if (!entry.matches().test(context)) continue;
            R result = Objects.requireNonNull(entry.handler().apply(context), "Crucifix handler returned null: " + entry.id());
            if (handled.test(result)) return result;
        }
        return pass;
    }
    public List<String> ids() { return entries.stream().map(Entry::id).toList(); }
}
