package io.github.arkosammy12.jemu.core.test.hardware.mos6502;

import io.github.arkosammy12.jemu.core.hardware.MOS6502;
import io.github.arkosammy12.jemu.core.test.hardware.TestProcessor;
import io.github.arkosammy12.jemu.core.test.nes.TestNES6502;

public sealed interface Test6502 extends TestProcessor<MOS6502TestCase> permits TestMOS6502, TestNES6502 {

    MOS6502.ReadWriteCycle getReadWriteCycle();

    int getPC();

    int getS();

    int getA();

    int getX();

    int getY();

    int getP();

}