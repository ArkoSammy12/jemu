package io.github.arkosammy12.jemu.core.spaceinvaders;

import io.github.arkosammy12.jemu.core.common.SystemController;

public class SpaceInvadersController implements SystemController {

    private final SpaceInvadersEmulator emulator;

    private int inp1;
    private int inp2;

    public SpaceInvadersController(SpaceInvadersEmulator emulator) {
        this.emulator = emulator;
    }

    @Override
    public void pressAction(Action action) {
        if (!(action instanceof SpaceInvadersController.Actions spaceInvaderAction)) {
            return;
        }
        switch (spaceInvaderAction) {
            case INSERT_COIN -> this.inp1 |= 1;
            case TWO_PLAYERS -> this.inp1 |= 1 << 1;
            case ONE_PLAYER -> this.inp1 |= 1 << 2;
            case PLAYER_ONE_FIRE -> this.inp1 |= 1 << 4;
            case PLAYER_ONE_LEFT -> this.inp1 |= 1 << 5;
            case PLAYER_ONE_RIGHT -> this.inp1 |= 1 << 6;

            case TILT -> this.inp2 |= 1 << 2;
            case PLAYER_TWO_FIRE -> this.inp2 |= 1 << 4;
            case PLAYER_TWO_LEFT -> this.inp2 |= 1 << 5;
            case PLAYER_TWO_RIGHT -> this.inp2 |= 1 << 6;
        }
    }

    @Override
    public void releaseAction(Action action) {
        if (!(action instanceof SpaceInvadersController.Actions spaceInvaderAction)) {
            return;
        }
        switch (spaceInvaderAction) {
            case TWO_PLAYERS -> this.inp1 &= ~(1 << 1);
            case ONE_PLAYER -> this.inp1 &= ~(1 << 2);
            case PLAYER_ONE_FIRE -> this.inp1 &= ~(1 << 4);
            case PLAYER_ONE_LEFT -> this.inp1 &= ~(1 << 5);
            case PLAYER_ONE_RIGHT -> this.inp1 &= ~(1 << 6);

            case TILT -> this.inp2 &= ~(1 << 2);
            case PLAYER_TWO_FIRE -> this.inp2 &= ~(1 << 4);
            case PLAYER_TWO_LEFT -> this.inp2 &= ~(1 << 5);
            case PLAYER_TWO_RIGHT -> this.inp2 &= ~(1 << 6);
        }
    }

    public int readINP1() {
        int ret = this.inp1;
        this.inp1 &= 0xFE;
        return ret;
    }

    public int readINP2() {
        SpaceInvadersHost host = this.emulator.getHost();
        return this.inp2 | (host.getExtraShips() & 0b11) | (host.getDifficulty() ? 1 << 3 : 0) | (host.hideCoinInfo() ? 1 << 7 : 0);
    }

    public enum Actions implements Action {
        INSERT_COIN("Insert coin"),
        TWO_PLAYERS("Two players"),
        ONE_PLAYER("One player"),
        PLAYER_ONE_FIRE("Player 1 Fire"),
        PLAYER_ONE_LEFT("Player 1 Left"),
        PLAYER_ONE_RIGHT("Player 1 Right"),

        TILT("Tilt"),
        PLAYER_TWO_FIRE("Player 2 Fire"),
        PLAYER_TWO_LEFT("Player 2 Left"),
        PLAYER_TWO_RIGHT("Player 2 Right"),
        ;

        private final String label;

        Actions(String label) {
            this.label = label;
        }

        @Override
        public String getLabel() {
            return this.label;
        }
    }

}
