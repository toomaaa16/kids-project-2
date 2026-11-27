package cli.command;

import app.*;

public class PauseCommand implements CLICommand {
    @Override
    public String commandName() {
        return "pause";
    }

    @Override
    public void execute(String args) {
        int sleepTime = Integer.parseInt(args.trim());
        try {
            Thread.sleep(sleepTime);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}






