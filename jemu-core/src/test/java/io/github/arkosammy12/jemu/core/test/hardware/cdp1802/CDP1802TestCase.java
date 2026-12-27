package io.github.arkosammy12.jemu.core.test.hardware.cdp1802;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestCase;

import java.util.List;

public class CDP1802TestCase implements SingleStepTestCase {

    @SerializedName("name")
    private String name;

    @SerializedName("initial")
    private CDP1802TestState initialState;

    @SerializedName("final")
    private CDP1802TestState finalState;

    @SerializedName("cycles")
    private List<List<Object>> cycles;

    @SerializedName("ports")
    private List<List<Object>> ports;

    public String getName() {
        return this.name;
    }

    @Override
    public CDP1802TestState getInitialState() {
        return this.initialState;
    }

    @Override
    public CDP1802TestState getFinalState() {
        return this.finalState;
    }

    public List<List<Object>> getCycles() {
        return this.cycles;
    }

    public List<PortElement> getPorts() {
        return this.ports.stream().map(PortElement::new).toList();
    }

    public static class PortElement {

        private final int port;
        private final int value;
        private final Type type;

        private PortElement(List<Object> array) {
            this.port = ((Number) array.getFirst()).intValue();
            this.value = ((Number) array.get(1)).intValue();
            this.type = switch ((String) array.get(2)) {
                case "r" -> Type.READ;
                default -> Type.WRITE;
            };
        }

        public int getPort() {
            return this.port;
        }

        public int getValue() {
            return this.value;
        }

        public Type getType() {
            return this.type;
        }

        public enum Type {
            READ,
            WRITE
        }

    }

}