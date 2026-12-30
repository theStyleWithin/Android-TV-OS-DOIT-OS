// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer.core;

import java.util.ArrayDeque;
import java.util.Deque;

/** Back and forward for one view. */
public final class History<T> {
    private final Deque<T> back = new ArrayDeque<>();
    private final Deque<T> forward = new ArrayDeque<>();
    private T current;

    public History(T start) {
        current = start;
    }

    public T current() {
        return current;
    }

    public void go(T next) {
        if (next.equals(current)) return;
        back.push(current);
        forward.clear();
        current = next;
    }

    public boolean canBack() {
        return !back.isEmpty();
    }

    public boolean canForward() {
        return !forward.isEmpty();
    }

    public void back() {
        if (!canBack()) return;
        forward.push(current);
        current = back.pop();
    }

    public void forward() {
        if (!canForward()) return;
        back.push(current);
        current = forward.pop();
    }
}
