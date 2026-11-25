package com.degreeplanner.testsupport;

import com.degreeplanner.persistence.PrerequisiteDao;

import java.util.Map;
import java.util.Set;

/**
 * A fake {@link PrerequisiteDao} that keeps links in a map instead of PostgreSQL.
 *
 * <p>Used by {@code PlannerServiceTest}, in particular to check that a link refused because of a cycle was never
 * saved. Step 9 of the build order.
 */
public class InMemoryPrerequisiteDao implements PrerequisiteDao {

    @Override
    public Map<String, Set<String>> findAll() {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    @Override
    public void add(String courseCode, String prerequisiteCode) {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    @Override
    public void remove(String courseCode, String prerequisiteCode) {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }
}
