package io.github.arkosammy12.jemu.core.test.ssts.intel8080;

import io.github.arkosammy12.jemu.core.common.Bus;
import io.github.arkosammy12.jemu.core.hardware.Intel8080;
import io.github.arkosammy12.jemu.core.test.cpu.TestIntel8080;
import io.github.arkosammy12.jemu.core.test.util.FlatTestBus;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class Intel8080TestCaseBench implements Intel8080.SystemBus {

    private final Intel8080TestCase testCase;
    private final TestIntel8080 cpu;
    private final FlatTestBus bus;

    public Intel8080TestCaseBench(Intel8080TestCase testCase) {
        this.testCase = testCase;
        this.cpu = new TestIntel8080(this);
        this.cpu.acceptTestCase(testCase);
        this.bus = new FlatTestBus();
        List<List<Integer>> ram = testCase.getInitialState().getRAM();
        for (List<Integer> ramElement : ram) {
            this.bus.writeByte(ramElement.get(0), ramElement.get(1));
        }
    }

    @Override
    public Bus getBus() {
        return this.bus;
    }

    public void runTest() {
        List<List<Object>> cycles = this.testCase.getCycles();
        for (List<Object> cycle : cycles) {
            this.cpu.cycle();
            // TODO: Test bus values
        }

        Intel8080TestState finalState = this.testCase.getFinalState();

        assertEquals(finalState.getRegisters().getPC(), this.cpu.getPC(), () -> "Test name: %s. Field: PC".formatted(testCase.getName()));
        assertEquals(finalState.getRegisters().getSP(), this.cpu.getSP(), () -> "Test name: %s. Field: SP".formatted(testCase.getName()));

        assertEquals(finalState.getRegisters().getA(), this.cpu.getA(), () -> "Test name: %s. Field: A".formatted(testCase.getName()));
        assertEquals(finalState.getRegisters().getB(), this.cpu.getB(), () -> "Test name: %s. Field: B".formatted(testCase.getName()));
        assertEquals(finalState.getRegisters().getFlags(), this.cpu.getFlags(), () -> "Test name: %s. Field: Flags".formatted(testCase.getName()));

        assertEquals(finalState.getRegisters().getC(), this.cpu.getC(), () -> "Test name: %s. Field: C".formatted(testCase.getName()));
        assertEquals(finalState.getRegisters().getD(), this.cpu.getD(), () -> "Test name: %s. Field: D".formatted(testCase.getName()));
        assertEquals(finalState.getRegisters().getE(), this.cpu.getE(), () -> "Test name: %s. Field: E".formatted(testCase.getName()));
        assertEquals(finalState.getRegisters().getH(), this.cpu.getH(), () -> "Test name: %s. Field: H".formatted(testCase.getName()));
        assertEquals(finalState.getRegisters().getL(), this.cpu.getL(), () -> "Test name: %s. Field: L".formatted(testCase.getName()));

        // TODO: Test control fields (halted, ei_pending, inte)

        List<List<Integer>> finalRam = finalState.getRAM();
        for (List<Integer> ramElement : finalRam) {
            int address = ramElement.get(0);
            int value = ramElement.get(1);
            assertEquals(value, this.bus.readByte(address), "Test name: %s. Address: $%04X (%d)".formatted(testCase.getName(), address, address));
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

}
