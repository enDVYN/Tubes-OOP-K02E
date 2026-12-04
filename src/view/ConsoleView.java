package view;

import controller.TerminalMode;
import world.GameWorld;

public class ConsoleView implements GameView {
    private final ConsoleRenderer renderer = new ConsoleRenderer();
    private final TerminalMode terminal;

    public ConsoleView(TerminalMode terminal) {
        this.terminal = terminal;
    }

    @Override
    public void render(GameWorld world, String error) {
        System.out.print(renderer.render(world, terminal.isRawMode(), error));
        System.out.flush();
    }
}
