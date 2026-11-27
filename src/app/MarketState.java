package app;

import app.AppConfig;
import servent.message.BasicMessage;
import servent.message.MessageType;
import servent.message.util.MessageUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class MarketState {
    private final ServentInfo self;
    private final Map<Integer, ServentInfo> members = new ConcurrentHashMap<>();
    private final Map<Integer, Long> lastSeen = new ConcurrentHashMap<>();
    private final ChordState chordState;
    private final Set<Integer> weakPrinted = ConcurrentHashMap.newKeySet();
    private final Set<Integer> strongPrinted = ConcurrentHashMap.newKeySet();
    private final Set<Integer> confirmedFailures = ConcurrentHashMap.newKeySet();
    private final Set<String> processedSearches = ConcurrentHashMap.newKeySet();
    private final Map<String, MarketItem> items = new ConcurrentHashMap<>();
    private final Set<ServentInfo> subscribers = ConcurrentHashMap.newKeySet();
    private final AtomicInteger localItemCounter = new AtomicInteger(0);

    private final AtomicLong lamportClock = new AtomicLong(0);
    private final Object mutexMonitor = new Object();
    private final PriorityQueue<MutexRequest> requestQueue = new PriorityQueue<>();
    private final Set<Integer> mutexReplies = new HashSet<>();
    private volatile MutexRequest myRequest = null;

    public MarketState(ServentInfo self) {
        this.self = self;
        this.chordState = new ChordState(self);
        addMember(self);
    }

    public void addMember(ServentInfo info) {
        if (info == null) {
            return;
        }
        if (strongPrinted.contains(info.getId()) && !members.containsKey(info.getId())) {
            return;
        }
        boolean newMember = !members.containsKey(info.getId());
        members.put(info.getId(), info);
        lastSeen.put(info.getId(), System.currentTimeMillis());
        if (newMember) {
            chordState.update(new ArrayList<>(members.values()));
            printNeighbors();
        }
    }

    public void removeMember(int nodeId) {
        members.remove(nodeId);
        lastSeen.remove(nodeId);
        weakPrinted.remove(nodeId);
        strongPrinted.add(nodeId);
        chordState.update(new ArrayList<>(members.values()));
        synchronized (mutexMonitor) {
            requestQueue.removeIf(req -> req.nodeId == nodeId);
            mutexReplies.add(nodeId);
            mutexMonitor.notifyAll();
        }
    }

    public ServentInfo getMember(int id) {
        return members.get(id);
    }

    public Collection<ServentInfo> allMembers() {
        return new ArrayList<>(members.values());
    }

    public List<ServentInfo> otherMembers() {
        List<ServentInfo> result = new ArrayList<>();
        for (ServentInfo info : members.values()) {
            if (info.getId() != self.getId()) {
                result.add(info);
            }
        }
        return result;
    }

    public List<ServentInfo> chordNeighbors() {
        return chordState.getNeighbors();
    }

    public void markSeen(int id) {
        if (strongPrinted.contains(id) && !members.containsKey(id)) {
            return;
        }
        lastSeen.put(id, System.currentTimeMillis());
    }

    public void addSubscriber(ServentInfo info) {
        subscribers.add(info);
    }

    public List<Integer> sortedMemberIds() {
        List<Integer> ids = new ArrayList<>(members.keySet());
        Collections.sort(ids);
        return ids;
    }

    public int successorId() {
        return chordState.getSuccessor().getId();
    }

    public int successorAfter(int nodeId) {
        return successorAfter(nodeId, -1);
    }

    public int successorAfter(int nodeId, int excludedId) {
        List<Integer> ids = sortedMemberIds();
        ids.remove(Integer.valueOf(nodeId));
        ids.remove(Integer.valueOf(excludedId));
        if (ids.isEmpty()) {
            return nodeId;
        }
        for (int id : ids) {
            if (id > nodeId) {
                return id;
            }
        }
        return ids.get(0);
    }

    public MarketItem listItem(String itemId, String name, int quantity) {
        int backupId = successorId();
        MarketItem item = new MarketItem(itemId, name, quantity, self.getId(), backupId, false);
        items.put(itemId, item);
        return item;
    }

    public String nextItemId() {
        return self.getListenerPort() + "-" + localItemCounter.incrementAndGet();
    }

    public void putItem(MarketItem item) {
        MarketItem oldItem = items.get(item.getItemId());
        if (oldItem != null && oldItem.isBackupOnly() && !item.isBackupOnly() &&
                oldItem.getBackupId() == self.getId() && item.getOwnerId() != self.getId()) {
            item.setBackupOnly(true);
            item.setBackupId(self.getId());
        }
        items.put(item.getItemId(), item);
    }

    public void putReplica(MarketItem item) {
        item.setBackupOnly(true);
        item.setBackupId(self.getId());
        items.put(item.getItemId(), item);
    }

    public MarketItem getItem(String itemId) {
        return items.get(itemId);
    }

    public List<MarketItem> searchLocal(String namePart) {
        List<MarketItem> result = new ArrayList<>();
        String lowered = namePart.toLowerCase();
        for (MarketItem item : items.values()) {
            if (!item.isBackupOnly() && item.getOwnerId() == self.getId() &&
                    item.getName().toLowerCase().contains(lowered)) {
                result.add(item);
            }
        }
        result.sort(Comparator.comparing(MarketItem::getItemId));
        return result;
    }

    public void broadcast(BasicMessage messageTemplate) {
        for (ServentInfo member : otherMembers()) {
            MessageUtil.sendMessage(messageTemplate.copyForReceiver(member));
        }
    }

    public void sendToChordNeighbors(BasicMessage messageTemplate) {
        for (ServentInfo member : chordNeighbors()) {
            MessageUtil.sendMessage(messageTemplate.copyForReceiver(member));
        }
    }

    public boolean markSearchSeen(String queryId) {
        return processedSearches.add(queryId);
    }

    public int searchTtl() {
        return Math.max(4, Math.min(AppConfig.chordSize, members.size() + 2));
    }

    public void forwardSearch(String queryId, ServentInfo origin, String query, int ttl, Set<Integer> visited) {
        if (ttl <= 0) {
            return;
        }
        visited.add(self.getId());
        String payload = queryId + ";" + MessageCodec.encodePeer(origin) + ";" + query + ";" + (ttl - 1) + ";" +
                joinIds(visited);
        for (ServentInfo neighbor : chordNeighbors()) {
            if (!visited.contains(neighbor.getId())) {
                MessageUtil.sendMessage(new BasicMessage(MessageType.SEARCH, self, neighbor, payload));
            }
        }
    }

    public void notifySubscribers(MarketItem item) {
        for (ServentInfo subscriber : subscribers) {
            MessageUtil.sendMessage(new BasicMessage(MessageType.NOTIFICATION, self, subscriber,
                    self.getId() + ";" + item.getItemId()));
        }
    }

    public void lock(String itemId) {
        long timestamp;
        synchronized (mutexMonitor) {
            timestamp = lamportClock.incrementAndGet();
            myRequest = new MutexRequest(timestamp, self.getId());
            requestQueue.add(myRequest);
            mutexReplies.clear();
            mutexReplies.add(self.getId());
        }

        for (ServentInfo member : otherMembers()) {
            MessageUtil.sendMessage(new BasicMessage(MessageType.MUTEX_REQUEST, self, member,
                    timestamp + ";" + self.getId() + ";" + itemId));
        }

        synchronized (mutexMonitor) {
            while (true) {
                int expectedReplies = members.size();
                boolean hasAllReplies = mutexReplies.size() >= expectedReplies;
                boolean firstInQueue = !requestQueue.isEmpty() && requestQueue.peek().equals(myRequest);
                if (hasAllReplies && firstInQueue) {
                    return;
                }
                try {
                    mutexMonitor.wait(100);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    public void unlock() {
        synchronized (mutexMonitor) {
            requestQueue.remove(myRequest);
            myRequest = null;
            mutexReplies.clear();
            mutexMonitor.notifyAll();
        }
        for (ServentInfo member : otherMembers()) {
            MessageUtil.sendMessage(new BasicMessage(MessageType.MUTEX_RELEASE, self, member,
                    self.getId() + ""));
        }
    }

    public void handleMutexRequest(long timestamp, int requesterId) {
        synchronized (mutexMonitor) {
            lamportClock.set(Math.max(lamportClock.get(), timestamp) + 1);
            requestQueue.add(new MutexRequest(timestamp, requesterId));
            mutexMonitor.notifyAll();
        }
        ServentInfo requester = members.get(requesterId);
        if (requester != null) {
            MessageUtil.sendMessage(new BasicMessage(MessageType.MUTEX_REPLY, self, requester,
                    lamportClock.get() + ";" + self.getId()));
        }
    }

    public void handleMutexReply(long timestamp, int replierId) {
        synchronized (mutexMonitor) {
            lamportClock.set(Math.max(lamportClock.get(), timestamp) + 1);
            mutexReplies.add(replierId);
            mutexMonitor.notifyAll();
        }
    }

    public void handleMutexRelease(int nodeId) {
        synchronized (mutexMonitor) {
            requestQueue.removeIf(req -> req.nodeId == nodeId);
            mutexMonitor.notifyAll();
        }
    }

    public void checkFailures() {
        long now = System.currentTimeMillis();
        for (Map.Entry<Integer, Long> entry : new HashMap<>(lastSeen).entrySet()) {
            int nodeId = entry.getKey();
            if (nodeId == self.getId()) {
                continue;
            }
            long silence = now - entry.getValue();
            if (silence > AppConfig.weakFailureLimit && weakPrinted.add(nodeId)) {
                System.out.println("[SYS-WEAK-FAIL] node:" + nodeId);
                askForFailureConfirmation(nodeId);
            }
            boolean confirmed = confirmedFailures.contains(nodeId) || otherMembers().size() <= 1;
            if (silence > AppConfig.strongFailureLimit && !confirmed) {
                askForFailureConfirmation(nodeId);
            }
            if (silence > AppConfig.strongFailureLimit && confirmed && !strongPrinted.contains(nodeId)) {
                System.out.println("[SYS-STRONG-FAIL] node:" + nodeId);
                removeMember(nodeId);
                takeoverBackup(nodeId);
            }
        }
    }

    private void askForFailureConfirmation(int nodeId) {
        for (ServentInfo member : otherMembers()) {
            if (member.getId() != nodeId) {
                MessageUtil.sendMessage(new BasicMessage(MessageType.FAILURE_CHECK, self, member, String.valueOf(nodeId)));
                return;
            }
        }
        confirmedFailures.add(nodeId);
    }

    public boolean isWeakFailed(int nodeId) {
        Long last = lastSeen.get(nodeId);
        return last == null || System.currentTimeMillis() - last > AppConfig.weakFailureLimit;
    }

    public void confirmFailure(int nodeId, boolean confirmed) {
        if (confirmed) {
            confirmedFailures.add(nodeId);
        }
    }

    private void takeoverBackup(int failedNodeId) {
        List<String> taken = new ArrayList<>();
        for (MarketItem item : items.values()) {
            if (item.isBackupOnly() && item.getOwnerId() == failedNodeId && item.getBackupId() == self.getId()) {
                item.setOwnerId(self.getId());
                item.setBackupOnly(false);
                item.setBackupId(successorId());
                taken.add(item.getItemId());
            }
        }
        if (!taken.isEmpty()) {
            System.out.println("[SYS-BACKUP-TAKEOVER] node:" + failedNodeId + " item_ids:" + String.join(",", taken));
            for (MarketItem item : items.values()) {
                if (taken.contains(item.getItemId())) {
                    broadcast(new BasicMessage(MessageType.ITEM_UPDATE, self, self, MessageCodec.encodeItem(item)));
                    createBackup(item);
                }
            }
        }
    }

    public void createBackup(MarketItem item) {
        ServentInfo backup = getMember(item.getBackupId());
        if (backup != null && backup.getId() != self.getId()) {
            MessageUtil.sendMessageNow(new BasicMessage(MessageType.ITEM_REPLICA, self, backup,
                    MessageCodec.encodeItem(item.copyAsBackup(backup.getId()))));
        }
    }

    private String joinIds(Set<Integer> ids) {
        List<String> values = new ArrayList<>();
        for (int id : ids) {
            values.add(String.valueOf(id));
        }
        return String.join(",", values);
    }

    public void leaveNetwork() {
        int newOwnerId = successorId();
        for (MarketItem item : new ArrayList<>(items.values())) {
            if (!item.isBackupOnly() && item.getOwnerId() == self.getId() && newOwnerId != self.getId()) {
                item.setOwnerId(newOwnerId);
                item.setBackupOnly(false);
                item.setBackupId(successorAfter(newOwnerId, self.getId()));
                broadcast(new BasicMessage(MessageType.ITEM_UPDATE, self, self, MessageCodec.encodeItem(item)));
                ServentInfo newOwner = getMember(newOwnerId);
                if (newOwner != null) {
                    MessageUtil.sendMessageNow(new BasicMessage(MessageType.ITEM_UPDATE, self, newOwner,
                            MessageCodec.encodeItem(item)));
                }
                createBackup(item);
            }
        }
        for (ServentInfo member : otherMembers()) {
            MessageUtil.sendMessageNow(new BasicMessage(MessageType.LEAVING, self, member, String.valueOf(self.getId())));
        }
    }

    public void printNeighbors() {
        List<Integer> ids = sortedMemberIds();
        if (ids.isEmpty()) {
            return;
        }
        int index = ids.indexOf(self.getId());
        if (index < 0) {
            return;
        }
        int prev = ids.get((index - 1 + ids.size()) % ids.size());
        List<String> neighbors = new ArrayList<>();
        neighbors.add(String.valueOf(prev));
        for (ServentInfo peer : chordNeighbors()) {
            String id = String.valueOf(peer.getId());
            if (!neighbors.contains(id)) {
                neighbors.add(id);
            }
        }
        System.out.println("[SYS-NEIGHBORS] my_id:" + self.getId() + " neighbors:" + String.join(",", neighbors));
    }

    private static class MutexRequest implements Comparable<MutexRequest> {
        private final long timestamp;
        private final int nodeId;

        private MutexRequest(long timestamp, int nodeId) {
            this.timestamp = timestamp;
            this.nodeId = nodeId;
        }

        @Override
        public int compareTo(MutexRequest other) {
            int timeCompare = Long.compare(timestamp, other.timestamp);
            if (timeCompare != 0) {
                return timeCompare;
            }
            return Integer.compare(nodeId, other.nodeId);
        }

        @Override
        public boolean equals(Object obj) {
            if (obj instanceof MutexRequest other) {
                return timestamp == other.timestamp && nodeId == other.nodeId;
            }
            return false;
        }

        @Override
        public int hashCode() {
            return Long.hashCode(timestamp) * 31 + Integer.hashCode(nodeId);
        }
    }
}





