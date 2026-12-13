package com.degreeplanner.ui;

import com.degreeplanner.domain.Term;

import java.util.Set;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/**
 * The small pieces every screen draws the same way: titles, hints, term badges and course "stations". Their look is
 * in degree-planner.css; this class only gives each piece its style classes.
 */
final class Visuals {

    /** Private: every method is static. */
    private Visuals() {
    }

    static Label screenTitle(String text) {
        return styled(new Label(text), "screen-title");
    }

    static Label sectionTitle(String text) {
        return styled(new Label(text), "section-title");
    }

    /** A line of help in a softer colour, wrapped to the width available. */
    static Label hint(String text) {
        Label label = styled(new Label(text), "hint");
        label.setWrapText(true);
        return label;
    }

    /** "Autumn" on ochre, or "Spring" on green. */
    static Label termBadge(Term term) {
        return styled(new Label(term == Term.AUTUMN ? "Autumn" : "Spring"), "term-badge",
                term == Term.AUTUMN ? "term-autumn" : "term-spring");
    }

    /**
     * A course drawn as a station: its code, then a badge per term it is given in. A course given in both terms
     * gets no badge: only the restriction is worth showing.
     */
    static HBox station(String code, Set<Term> offeredIn) {
        HBox station = new HBox(styled(new Label(code), "station-code"));
        station.getStyleClass().add("station");
        station.setAlignment(Pos.CENTER_LEFT);
        if (offeredIn.size() == 1) {
            station.getChildren().add(termBadge(offeredIn.iterator().next()));
        }
        return station;
    }

    private static Label styled(Label label, String... styleClasses) {
        label.getStyleClass().addAll(styleClasses);
        return label;
    }
}
