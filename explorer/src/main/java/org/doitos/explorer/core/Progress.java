// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer.core;

/** Lets a long job report what it is doing and be stopped. */
public interface Progress {
    default void step(String name) {}

    default boolean cancelled() {
        return false;
    }

    Progress NONE = new Progress() {};
}
