package cli;

import app.Cancellable;
import app.*;
import cli.command.BuyCommand;
import cli.command.CLICommand;
import cli.command.InfoCommand;
import cli.command.ListItemCommand;
import cli.command.PauseCommand;
import cli.command.SearchCommand;
import cli.command.StopCommand;
import cli.command.SubscribeCommand;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class CLIParser implements Runnable, Cancellable {
    private volatile boolean working = true;
    private final List<CLICommand> commandList = new ArrayList<>();

    public CLIParser(Cancellable... cancellables) {
        commandList.add(new ListItemCommand());
        commandList.add(new SearchCommand());
        commandList.add(new SubscribeCommand());
        commandList.add(new BuyCommand());
        commandList.add(new InfoCommand());
        commandList.add(new PauseCommand());
        commandList.add(new StopCommand(this, cancellables));
    }

    @Override
    public void run() {
        Scanner sc = new Scanner(System.in);
        while (working) {
            String commandLine = sc.nextLine();
            int spacePos = commandLine.indexOf(" ");
            String commandName = spacePos == -1 ? commandLine : commandLine.substring(0, spacePos);
            String commandArgs = spacePos == -1 ? null : commandLine.substring(spacePos + 1);

            boolean found = false;
            for (CLICommand cliCommand : commandList) {
                if (cliCommand.commandName().equals(commandName)) {
                    cliCommand.execute(commandArgs);
                    found = true;
                    break;
                }
            }
            if (!found) {
                AppConfig.timestampedErrorPrint("Unknown command: " + commandName);
            }
        }
        sc.close();
    }

    @Override
    public void stop() {
        working = false;
    }
}






