package com.example.spacemission.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocationTest {

    @Test
    void everyOrbitCirclesABodyAndABodyHasNoParent() {
        for (Location location : Location.values()) {
            if (location.kind() == Location.Kind.ORBIT) {
                assertThat(location.parent()).hasValueSatisfying(
                        parent -> assertThat(parent.kind()).isEqualTo(Location.Kind.BODY));
            } else {
                assertThat(location.parent()).isEmpty();
            }
        }
    }

    @Test
    void labelsAreReadableAndUnique() {
        assertThat(Arrays.stream(Location.values()).map(Location::label))
                .allMatch(label -> !label.isBlank())
                .doesNotHaveDuplicates();
    }

    @Test
    void eachOrbitBelongsToTheBodyItIsNamedAfter() {
        assertThat(Location.LEO.parent()).contains(Location.EARTH);
        assertThat(Location.GEO.parent()).contains(Location.EARTH);
        assertThat(Location.LLO.parent()).contains(Location.MOON);
        assertThat(Location.LMO.parent()).contains(Location.MARS);
        assertThat(Location.LVO.parent()).contains(Location.VENUS);
        assertThat(Location.MARS.label()).isEqualTo("Mars");
        assertThat(Location.LEO.label()).isEqualTo("Low Earth orbit");
    }

    @Test
    void parseIgnoresCaseAndSurroundingSpaces() {
        assertThat(Location.parse("LEO")).isEqualTo(Location.LEO);
        assertThat(Location.parse("  mars ")).isEqualTo(Location.MARS);
    }

    @Test
    void parseRejectsAnUnknownCodeAndListsTheValidOnes() {
        assertThatThrownBy(() -> Location.parse("PLUTO"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageStartingWith("Unknown location: PLUTO (valid: EARTH, LEO, GEO, MOON")
                .hasMessageEndingWith("LVO)");
    }

    @Test
    void aParentIsAlwaysListedBeforeItsOrbits() {
        for (Location location : Location.values()) {
            location.parent().ifPresent(parent -> assertThat(parent.ordinal()).isLessThan(location.ordinal()));
        }
    }
}
