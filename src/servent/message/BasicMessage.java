package servent.message;

import app.*;


import java.io.Serializable;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

public class BasicMessage implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final AtomicInteger messageCounter = new AtomicInteger(0);

    private final MessageType messageType;
    private final ServentInfo sender;
    private final ServentInfo receiver;
    private final String messageText;
    private final int messageId;

    public BasicMessage(MessageType messageType, ServentInfo sender, ServentInfo receiver, String messageText) {
        this.messageType = messageType;
        this.sender = sender;
        this.receiver = receiver;
        this.messageText = messageText == null ? "" : messageText;
        this.messageId = messageCounter.getAndIncrement();
    }

    public MessageType getMessageType() {
        return messageType;
    }

    public ServentInfo getSender() {
        return sender;
    }

    public ServentInfo getReceiver() {
        return receiver;
    }

    public String getMessageText() {
        return messageText;
    }

    public int getMessageId() {
        return messageId;
    }

    public BasicMessage copyForReceiver(ServentInfo newReceiver) {
        return new BasicMessage(messageType, sender, newReceiver, messageText);
    }

    @Override
    public String toString() {
        return "[" + sender.getId() + "|" + sender.getListenerPort() + "|" + messageId + "|" +
                messageText + "|" + messageType + "|" + receiver.getListenerPort() + "|" + receiver.getId() + "]";
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof BasicMessage other) {
            return messageId == other.messageId && Objects.equals(sender, other.sender);
        }
        return false;
    }

    @Override
    public int hashCode() {
        return Objects.hash(messageId, sender);
    }
}






