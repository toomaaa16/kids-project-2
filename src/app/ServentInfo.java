package app;

import app.AppConfig;

import java.io.Serializable;
import java.util.Objects;

public class ServentInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String ipAddress;
    private final int listenerPort;
    private final int id;

    public ServentInfo(String ipAddress, int listenerPort) {
        this.ipAddress = ipAddress;
        this.listenerPort = listenerPort;
        this.id = AppConfig.chordHash(listenerPort);
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public int getListenerPort() {
        return listenerPort;
    }

    public int getId() {
        return id;
    }

    @Override
    public String toString() {
        return ipAddress + ":" + listenerPort + "(" + id + ")";
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof ServentInfo other) {
            return listenerPort == other.listenerPort && ipAddress.equals(other.ipAddress);
        }
        return false;
    }

    @Override
    public int hashCode() {
        return Objects.hash(ipAddress, listenerPort);
    }
}






