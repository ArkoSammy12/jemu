package io.github.arkosammy12.jemu.core.test.ssts.intel8080;

import io.github.arkosammy12.jemu.core.common.Bus;
import io.github.arkosammy12.jemu.core.hardware.Intel8080;
import io.github.arkosammy12.jemu.core.test.cpu.TestIntel8080;
import io.github.arkosammy12.jemu.core.test.util.FlatTestBus;
import it.unimi.dsi.fastutil.ints.Int2ByteArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ByteMap;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class Intel8080TestCaseBench implements Intel8080.SystemBus {

    private final Intel8080TestCase testCase;
    private final TestIntel8080 cpu;
    private final Intel8080Bus bus;

    public Intel8080TestCaseBench(Intel8080TestCase testCase) {
        this.testCase = testCase;
        this.cpu = new TestIntel8080(this);
        this.cpu.acceptTestCase(testCase);
        this.bus = new Intel8080Bus();
        List<List<Integer>> ram = testCase.getInitialState().getRAM();
        for (List<Integer> ramElement : ram) {
            this.bus.writeByte(ramElement.get(0), ramElement.get(1));
        }
        List<List<Object>> ports = testCase.getPorts();
        for (List<Object> port : ports) {
            this.bus.ports.put(((Number) port.get(0)).intValue(), ((Number) port.get(1)).byteValue());
        }
    }

    @Override
    public Bus getBus() {
        return this.bus;
    }

    public void runTest() {
        /*
        if (this.testCase.getName().startsWith("HLT")) {
            return;
        }
         */

        List<List<Object>> cycles = this.testCase.getCycles();
        for (List<Object> cycle : cycles) {
            this.cpu.cycle();
            // TODO: Test bus values
        }

        int pcOffset = 0;
        List<List<Object>> nextCycles = this.testCase.getNextCycles();
        for (List<Object> nextCycle : nextCycles) {
            pcOffset = 1;
            this.cpu.cycle();
            // TODO: Test bus values
        }

        Intel8080TestState finalState = this.testCase.getFinalState();

        assertEquals(finalState.getRegisters().getPC(), (this.cpu.getPC() - pcOffset ) & 0xFFFF, () -> "%s. Field: PC".formatted(this.getTestIdentifier()));
        assertEquals(finalState.getRegisters().getSP(), this.cpu.getSP(), () -> "%s. Field: SP".formatted(this.getTestIdentifier()));

        assertEquals(finalState.getRegisters().getA(), this.cpu.getA(), () -> "%s. Field: A".formatted(this.getTestIdentifier()));
        assertEquals(finalState.getRegisters().getFlags(), this.cpu.getFlags(), () -> "Test name: %s. Field: Flags".formatted(this.getTestIdentifier()));

        assertEquals(finalState.getRegisters().getB(), this.cpu.getB(), () -> "%s. Field: B".formatted(this.getTestIdentifier()));

        assertEquals(finalState.getRegisters().getC(), this.cpu.getC(), () -> "%s. Field: C".formatted(this.getTestIdentifier()));
        assertEquals(finalState.getRegisters().getD(), this.cpu.getD(), () -> "%s. Field: D".formatted(this.getTestIdentifier()));
        assertEquals(finalState.getRegisters().getE(), this.cpu.getE(), () -> "%s. Field: E".formatted(this.getTestIdentifier()));
        assertEquals(finalState.getRegisters().getH(), this.cpu.getH(), () -> "%s. Field: H".formatted(this.getTestIdentifier()));
        assertEquals(finalState.getRegisters().getL(), this.cpu.getL(), () -> "%s. Field: L".formatted(this.getTestIdentifier()));

        assertEquals(finalState.getControl().getHalted(), this.cpu.isHalted(), () -> "%s. Field: Halted".formatted(this.getTestIdentifier()));

        // TODO: Test control fields (ei_pending, inte)

        List<List<Integer>> finalRam = finalState.getRAM();
        for (List<Integer> ramElement : finalRam) {
            int address = ramElement.get(0);
            int value = ramElement.get(1);
            assertEquals(value, this.bus.readByte(address), "%s. Address: $%04X (%d)".formatted(this.getTestIdentifier(), address, address));
        }
    }

    @Override
    public boolean getINT() {
        return false;
    }

    @Override
    public boolean getHOLD() {
        return false;
    }

    @Override
    public boolean getREADY() {
        return false;
    }

    @Override
    public boolean getRESET() {
        return false;
    }

    private String getTestIdentifier() {
        return "Test name: %s. Bytes: [%s]. Index: %d".formatted(this.testCase.getName(), this.testCase.getBytes().stream().map("%02X"::formatted).collect(Collectors.joining(", ")), this.testCase.getIndex());
    }

    private class Intel8080Bus extends FlatTestBus {

        private final Int2ByteMap ports = new Int2ByteArrayMap();

        @Override
        public int readByte(int address) {
            if (cpu.getMStatus() == Intel8080.MStatus.INPUT_READ) {
                return (int) this.ports.computeIfAbsent(address & 0xFF, _ -> (byte) 0) & 0xFF;
            } else {
                return super.readByte(address);
            }
        }

        @Override
        public void writeByte(int address, int value) {
            if (cpu.getMStatus() == Intel8080.MStatus.OUTPUT_WRITE) {
                this.ports.put(address & 0xFF, (byte) value);
            } else {
                super.writeByte(address, value);
            }
        }

    }

}
