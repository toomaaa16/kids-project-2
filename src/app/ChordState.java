package app;

import app.AppConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class ChordState {
    private final ServentInfo self;
    private final int chordLevel;
    private ServentInfo predecessor;
    private ServentInfo[] fingerTable;

    public ChordState(ServentInfo self) {
        this.self = self;
        int level = 1;
        int size = AppConfig.chordSize;
        while (size > 2) {
            size /= 2;
            level++;
        }
        chordLevel = level;
        fingerTable = new ServentInfo[chordLevel];
    }

    public void update(List<ServentInfo> members) {
        List<ServentInfo> sorted = new ArrayList<>(members);
        sorted.sort(Comparator.comparingInt(ServentInfo::getId));
        if (sorted.isEmpty()) {
            return;
        }
        predecessor = findPredecessor(sorted);
        for (int i = 0; i < chordLevel; i++) {
            int start = Math.floorMod(self.getId() + (1 << i), AppConfig.chordSize);
            fingerTable[i] = findSuccessor(sorted, start);
        }
    }

    public ServentInfo getPredecessor() {
        return predecessor;
    }

    public ServentInfo getSuccessor() {
        if (fingerTable.length == 0) {
            return self;
        }
        return fingerTable[0] == null ? self : fingerTable[0];
    }

    public List<ServentInfo> getNeighbors() {
        Set<ServentInfo> result = new LinkedHashSet<>();
        if (predecessor != null && predecessor.getId() != self.getId()) {
            result.add(predecessor);
        }
        for (ServentInfo peer : fingerTable) {
            if (peer != null && peer.getId() != self.getId()) {
                result.add(peer);
            }
        }
        return new ArrayList<>(result);
    }

    private ServentInfo findPredecessor(List<ServentInfo> sorted) {
        ServentInfo previous = sorted.get(sorted.size() - 1);
        for (ServentInfo peer : sorted) {
            if (peer.getId() == self.getId()) {
                return previous;
            }
            previous = peer;
        }
        return self;
    }

    private ServentInfo findSuccessor(List<ServentInfo> sorted, int key) {
        for (ServentInfo peer : sorted) {
            if (peer.getId() >= key) {
                return peer;
            }
        }
        return sorted.get(0);
    }
}





