package servent;

import app.*;
import servent.message.BasicMessage;
import servent.message.MessageType;
import servent.message.util.MessageUtil;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SimpleServentListener implements Runnable, app.Cancellable {
    private volatile boolean working = true;
    private final ExecutorService threadPool = Executors.newWorkStealingPool();

    @Override
    public void run() {
        try (ServerSocket listenerSocket = new ServerSocket(AppConfig.myServentInfo.getListenerPort(), 100)) {
            listenerSocket.setSoTimeout(1000);
            while (working) {
                try {
                    Socket clientSocket = listenerSocket.accept();
                    BasicMessage clientMessage = MessageUtil.readMessage(clientSocket);
                    if (working && clientMessage != null) {
                        try {
                            threadPool.submit(() -> handleMessage(clientMessage));
                        } catch (RejectedExecutionException ignored) { }
                    }
                } catch (SocketTimeoutException ignored) { }
            }
        } catch (IOException e) {
            AppConfig.timestampedErrorPrint("Couldn't open listener socket on " +
                    AppConfig.myServentInfo.getListenerPort());
            System.exit(0);
        }
    }

    private void handleMessage(BasicMessage message) {
        AppConfig.marketState.addMember(message.getSender());
        AppConfig.marketState.markSeen(message.getSender().getId());

        switch (message.getMessageType()) {
            case JOIN -> handleJoin(message);
            case MEMBERS -> handleMembers(message);
            case PING -> MessageUtil.sendMessage(new BasicMessage(MessageType.PONG, AppConfig.myServentInfo,
                    message.getSender(), ""));
            case PONG -> AppConfig.marketState.markSeen(message.getSender().getId());
            case SUBSCRIBE -> AppConfig.marketState.addSubscriber(message.getSender());
            case NOTIFICATION -> handleNotification(message);
            case SEARCH -> handleSearch(message);
            case SEARCH_RESULT -> printSearchResult(MessageCodec.decodeItem(message.getMessageText()));
            case ITEM_UPDATE -> AppConfig.marketState.putItem(MessageCodec.decodeItem(message.getMessageText()));
            case ITEM_REPLICA -> AppConfig.marketState.putReplica(MessageCodec.decodeItem(message.getMessageText()));
            case FAILURE_CHECK -> handleFailureCheck(message);
            case FAILURE_CHECK_RESPONSE -> handleFailureCheckResponse(message);
            case LEAVING -> AppConfig.marketState.removeMember(Integer.parseInt(message.getMessageText()));
            case MUTEX_REQUEST -> handleMutexRequest(message);
            case MUTEX_REPLY -> handleMutexReply(message);
            case MUTEX_RELEASE -> AppConfig.marketState.handleMutexRelease(Integer.parseInt(message.getMessageText()));
            case POISON -> stop();
        }
    }

    private void handleJoin(BasicMessage message) {
        AppConfig.marketState.addMember(message.getSender());
        String members = MessageCodec.encodeMembers(AppConfig.marketState.allMembers());
        MessageUtil.sendMessage(new BasicMessage(MessageType.MEMBERS, AppConfig.myServentInfo,
                message.getSender(), members));
        AppConfig.marketState.broadcast(new BasicMessage(MessageType.MEMBERS, AppConfig.myServentInfo,
                AppConfig.myServentInfo, members));
    }

    private void handleMembers(BasicMessage message) {
        for (ServentInfo member : MessageCodec.decodeMembers(message.getMessageText())) {
            AppConfig.marketState.addMember(member);
        }
    }

    private void handleNotification(BasicMessage message) {
        String[] parts = message.getMessageText().split(";");
        System.out.println("[MARKET-NOTIFICATION] node:" + parts[0] + " posted item_id:" + parts[1]);
    }

    private void handleSearch(BasicMessage message) {
        String[] parts = message.getMessageText().split(";", 5);
        if (parts.length < 5) {
            List<MarketItem> oldResults = AppConfig.marketState.searchLocal(message.getMessageText());
            for (MarketItem item : oldResults) {
                MessageUtil.sendMessage(new BasicMessage(MessageType.SEARCH_RESULT, AppConfig.myServentInfo,
                        message.getSender(), MessageCodec.encodeItem(item)));
            }
            return;
        }
        String queryId = parts[0];
        ServentInfo origin = MessageCodec.decodePeer(parts[1]);
        String query = parts[2];
        int ttl = Integer.parseInt(parts[3]);
        Set<Integer> visited = parseVisited(parts[4]);
        if (!AppConfig.marketState.markSearchSeen(queryId)) {
            return;
        }
        List<MarketItem> results = AppConfig.marketState.searchLocal(query);
        for (MarketItem item : results) {
            MessageUtil.sendMessage(new BasicMessage(MessageType.SEARCH_RESULT, AppConfig.myServentInfo,
                    origin, MessageCodec.encodeItem(item)));
        }
        visited.add(message.getSender().getId());
        AppConfig.marketState.forwardSearch(queryId, origin, query, ttl, visited);
    }

    private Set<Integer> parseVisited(String value) {
        Set<Integer> result = new LinkedHashSet<>();
        if (value == null || value.isBlank()) {
            return result;
        }
        for (String part : value.split(",")) {
            if (!part.isBlank()) {
                result.add(Integer.parseInt(part));
            }
        }
        return result;
    }

    private void handleFailureCheck(BasicMessage message) {
        int suspectedNodeId = Integer.parseInt(message.getMessageText());
        boolean confirmed = AppConfig.marketState.isWeakFailed(suspectedNodeId);
        MessageUtil.sendMessage(new BasicMessage(MessageType.FAILURE_CHECK_RESPONSE, AppConfig.myServentInfo,
                message.getSender(), suspectedNodeId + ";" + confirmed));
    }

    private void handleFailureCheckResponse(BasicMessage message) {
        String[] parts = message.getMessageText().split(";");
        AppConfig.marketState.confirmFailure(Integer.parseInt(parts[0]), Boolean.parseBoolean(parts[1]));
    }

    private void handleMutexRequest(BasicMessage message) {
        String[] parts = message.getMessageText().split(";");
        AppConfig.marketState.handleMutexRequest(Long.parseLong(parts[0]), Integer.parseInt(parts[1]));
    }

    private void handleMutexReply(BasicMessage message) {
        String[] parts = message.getMessageText().split(";");
        AppConfig.marketState.handleMutexReply(Long.parseLong(parts[0]), Integer.parseInt(parts[1]));
    }

    public static void printSearchResult(MarketItem item) {
        System.out.println("[MARKET-SEARCH-RESULT] item_id:" + item.getItemId() +
                " name:\"" + item.getName() + "\" qty:" + item.getQuantity() +
                " owner_id:" + item.getOwnerId());
    }

    @Override
    public void stop() {
        working = false;
        threadPool.shutdownNow();
    }
}






