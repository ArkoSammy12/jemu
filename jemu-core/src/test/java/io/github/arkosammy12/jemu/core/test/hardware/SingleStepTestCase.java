package io.github.arkosammy12.jemu.core.test.hardware;

import java.util.List;

public interface SingleStepTestCase {

    String getName();

    State getInitialState();

    State getFinalState();

    interface State {

        RAM getRAM();

        class RAM {

            private final List<Element> elements;

            public RAM(List<List<Integer>> ram) {
                this.elements = ram.stream().map(list -> new Element(list.getFirst(), list.get(1))).toList();
            }

            public List<Element> getElements() {
                return this.elements;
            }

            public record Element(int address, int value) {}

        }

    }

}