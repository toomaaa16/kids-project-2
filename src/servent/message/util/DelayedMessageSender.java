package servent.message.util;

import app.AppConfig;
import servent.message.BasicMessage;
import servent.message.MessageType;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Random;

public class DelayedMessageSender implements Runnable {
    private static final Random random = new Random();
    private final BasicMessage messageToSend;
    private final int maxDelay;

    public DelayedMessageSender(BasicMessage messageToSend) {
        this(messageToSend, 300);
    }

    public DelayedMessageSender(BasicMessage messageToSend, int maxDelay) {
        this.messageToSend = messageToSend;
        this.maxDelay = maxDelay;
    }

    @Override
    public void run() {
        if (maxDelay > 0) {
            try {
                Thread.sleep(random.nextInt(maxDelay));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        try (Socket sendSocket = new Socket(messageToSend.getReceiver().getIpAddress(),
                messageToSend.getReceiver().getListenerPort());
             ObjectOutputStream oos = new ObjectOutputStream(sendSocket.getOutputStream())) {
            oos.writeObject(messageToSend);
            oos.flush();
        } catch (IOException e) {
            MessageType type = messageToSend.getMessageType();
            if (type != MessageType.PING && type != MessageType.PONG && type != MessageType.LEAVING) {
                AppConfig.timestampedErrorPrint("Couldn't send message " + messageToSend);
            }
        }
    }
}






