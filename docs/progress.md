# Progress: Degree Planner

_Last updated: 3 November 2026_

## 1. Finished

| Step | What | Tests | Commit |
|---|---|---|---|
| 0 | Maven setup: Java 17, JavaFX 17.0.16, JUnit 5.14.4, Surefire 3.5.6 | – | `bc2b20c` |
| 1 | `Course`: immutable (`final` fields), rejects a blank code and credits ≤ 0 | 3 | `105c361` |
| 2 | `PrerequisiteGraph`: two maps (`prerequisites`, `dependents`) kept in sync by `addPrerequisite`; refuses self-loops and unknown courses; `addCourse` is idempotent; getters return read-only sets | 7 | `1d0b5cd` |

Also: `docs/guide.pdf` (the study and defence guide), not committed yet.

## 2. Where we are now

**Step 3, `CycleDetector`** (DFS with WHITE/GRAY/BLACK, guide section 2.1), done as a fill-in-the-blank exercise.

- `CycleDetectorTest`: 6 tests, complete. They are the specification.
- `CycleDetector`: skeleton with 6 `TODO BLANK`s. **Blank 1 is started but unfinished**: line 62, `for ()`, does not compile yet. Blanks 2–6 are empty.
- `CycleDetector.java` and `CycleDetectorTest.java` are **not committed yet**.

**Exact next step:** finish blank 1 (a for-each loop over `courses` that puts `Colour.WHITE` into `colour`), then blanks 2 → 6, then run `mvn clean test` until you get **16 tests, 0 failures**. Then the code review, then commit. After that, step 4 is `TopologicalSorter` (Kahn's algorithm).

## 3. Concepts

**Learned:** Maven (`pom.xml`, coordinates, the `test` scope, transitive dependencies, Surefire) ·
TDD (red → green → refactor, a test list, triangulation, watching a test fail first) ·
JUnit 5 (`assertEquals`, `assertThrows`, lambdas, `@Test`, static imports) ·
exceptions (`IllegalArgumentException`, checked vs unchecked, fail fast) · `final` and immutability ·
`null` and the short-circuit `||` · `Map`/`Set`, `HashMap`/`HashSet`, references, `putIfAbsent`,
read-only views · encapsulation and invariants · guard clauses (validate, then mutate) ·
git (`status`, the staging area, `add`, `commit`, `push`).

**In progress (step 3):** `enum`, `Optional`, recursion, `TreeSet`, a static method with a private constructor, varargs, Javadoc.

**Worth reviewing.** These points caused hesitation during our sessions; edit this list with your own:
- the difference between TDD "red" (a test fails because a feature is missing) and a build that is broken for another reason;
- why a test class not named `*Test` is dangerous: Surefire silently skips it and still prints BUILD SUCCESS;
- with VS Code open, use `mvn clean test`, otherwise Maven may run VS Code's stale class files.

## 4. Open questions and decisions

- **`Course` name:** not validated in Java, but the planned database column is `NOT NULL`. Add a rule?
- **`docs/guide.pdf`:** commit it? The script that generated it was not saved, so updating the guide means rebuilding that script.
- **Packages:** everything is still in `com.degreeplanner`. When should we split it into `domain` / `algorithm` / `persistence` / `service` / `ui`?
- **PostgreSQL:** `psql` is not on the PATH. Check the installation before step 7.
- **Small cleanup:** `App.java` still imports the unused `javax.swing.plaf.LabelUI`.
