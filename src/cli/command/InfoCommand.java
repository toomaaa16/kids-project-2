package cli.command;

import app.*;

import java.util.ArrayList;
import java.util.List;

public class InfoCommand implements CLICommand {
    @Override
    public String commandName() {
        return "info";
    }

    @Override
    public void execute(String args) {
        AppConfig.timestampedStandardPrint("Me: " + AppConfig.myServentInfo);
        AppConfig.timestampedStandardPrint("Members: " + AppConfig.marketState.sortedMemberIds());
        List<Integer> neighbors = new ArrayList<>();
        for (ServentInfo peer : AppConfig.marketState.chordNeighbors()) {
            neighbors.add(peer.getId());
        }
        AppConfig.timestampedStandardPrint("Chord neighbors: " + neighbors);
    }
}






