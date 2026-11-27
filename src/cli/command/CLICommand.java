package cli.command;

import app.*;

public interface CLICommand {
    String commandName();
    void execute(String args);
}






