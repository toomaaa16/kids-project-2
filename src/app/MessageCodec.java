package app;


import java.util.ArrayList;
import java.util.List;

public class MessageCodec {
    public static String encodePeer(ServentInfo info) {
        return info.getIpAddress() + ":" + info.getListenerPort();
    }

    public static ServentInfo decodePeer(String value) {
        String[] parts = value.split(":");
        return new ServentInfo(parts[0], Integer.parseInt(parts[1]));
    }

    public static String encodeMembers(Iterable<ServentInfo> members) {
        List<String> encoded = new ArrayList<>();
        for (ServentInfo member : members) {
            encoded.add(encodePeer(member));
        }
        return String.join(",", encoded);
    }

    public static List<ServentInfo> decodeMembers(String value) {
        List<ServentInfo> result = new ArrayList<>();
        if (value == null || value.isBlank()) {
            return result;
        }
        String[] parts = value.split(",");
        for (String part : parts) {
            if (!part.isBlank()) {
                result.add(decodePeer(part));
            }
        }
        return result;
    }

    public static String encodeItem(MarketItem item) {
        return item.getItemId() + "|" + item.getName().replace("|", " ") + "|" + item.getQuantity() + "|" +
                item.getOwnerId() + "|" + item.getBackupId() + "|" + item.isBackupOnly();
    }

    public static MarketItem decodeItem(String value) {
        String[] parts = value.split("\\|");
        return new MarketItem(parts[0], parts[1], Integer.parseInt(parts[2]), Integer.parseInt(parts[3]),
                Integer.parseInt(parts[4]), Boolean.parseBoolean(parts[5]));
    }
}






