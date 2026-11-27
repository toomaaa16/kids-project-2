package cli.command;

import app.*;
import servent.SimpleServentListener;
import servent.message.BasicMessage;
import servent.message.MessageType;
import servent.message.util.MessageUtil;

import java.util.LinkedHashSet;
import java.util.Set;

public class SearchCommand implements CLICommand {
    @Override
    public String commandName() {
        return "search";
    }

    @Override
    public void execute(String args) {
        if (args == null || args.isBlank()) {
            AppConfig.timestampedErrorPrint("Usage: search [name]");
            return;
        }
        for (MarketItem item : AppConfig.marketState.searchLocal(args)) {
            SimpleServentListener.printSearchResult(item);
        }
        String queryId = AppConfig.myServentInfo.getId() + "-" + System.nanoTime();
        AppConfig.marketState.markSearchSeen(queryId);
        Set<Integer> visited = new LinkedHashSet<>();
        visited.add(AppConfig.myServentInfo.getId());
        String payload = queryId + ";" + MessageCodec.encodePeer(AppConfig.myServentInfo) + ";" + args + ";" +
                AppConfig.marketState.searchTtl() + ";" + AppConfig.myServentInfo.getId();
        AppConfig.marketState.chordNeighbors().forEach(member ->
                MessageUtil.sendMessage(new BasicMessage(MessageType.SEARCH, AppConfig.myServentInfo, member, payload)));
    }
}






