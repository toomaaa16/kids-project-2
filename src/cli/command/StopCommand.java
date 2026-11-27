package cli.command;

import app.*;
import app.Cancellable;

public class StopCommand implements CLICommand {
    private final Cancellable cliParser;
    private final Cancellable[] cancellables;

    public StopCommand(Cancellable cliParser, Cancellable... cancellables) {
        this.cliParser = cliParser;
        this.cancellables = cancellables;
    }

    @Override
    public String commandName() {
        return "stop";
    }

    @Override
    public void execute(String args) {
        AppConfig.marketState.leaveNetwork();
        for (Cancellable cancellable : cancellables) {
            cancellable.stop();
        }
        cliParser.stop();
        AppConfig.timestampedStandardPrint("Stopping servent " + AppConfig.myServentInfo);
    }
}






