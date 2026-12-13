package com.degreeplanner.algorithm;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * A "what if" question: which courses the student fails, and which they postpone. Step 18 of the build order.
 *
 * @param failed    courses in progress that the student fails: they have to be taken again; copied, read-only,
 *                  sorted
 * @param postponed courses still to plan that the student takes at least one semester later than planned; copied,
 *                  read-only, sorted
 */
public record WhatIfScenario(Set<String> failed, Set<String> postponed) {

    /** No change: the plan as it is. */
    public static final WhatIfScenario NONE = new WhatIfScenario(Set.of(), Set.of());

    public WhatIfScenario {
        failed = Collections.unmodifiableSet(new TreeSet<>(Objects.requireNonNull(failed, "failed")));
        postponed = Collections.unmodifiableSet(new TreeSet<>(Objects.requireNonNull(postponed, "postponed")));
    }
}
