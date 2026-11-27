package servent.message.util;

import app.AppConfig;
import servent.message.BasicMessage;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.net.Socket;

public class MessageUtil {
    public static final boolean MESSAGE_UTIL_PRINTING = false;

    public static BasicMessage readMessage(Socket socket) {
        BasicMessage clientMessage = null;
        try (ObjectInputStream ois = new ObjectInputStream(socket.getInputStream())) {
            clientMessage = (BasicMessage) ois.readObject();
        } catch (IOException e) {
            AppConfig.timestampedErrorPrint("Error in reading socket on " + socket.getInetAddress());
        } catch (ClassNotFoundException e) {
            AppConfig.timestampedErrorPrint("Unknown message class.");
        }
        if (MESSAGE_UTIL_PRINTING && clientMessage != null) {
            AppConfig.timestampedStandardPrint("Got message " + clientMessage);
        }
        return clientMessage;
    }

    public static void sendMessage(BasicMessage message) {
        Thread delayedSender = new Thread(new DelayedMessageSender(message));
        delayedSender.start();
    }

    public static void sendMessageNow(BasicMessage message) {
        new DelayedMessageSender(message, 0).run();
    }
}






