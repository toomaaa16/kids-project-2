package app;

import app.AppConfig;
import servent.message.BasicMessage;
import servent.message.MessageType;
import servent.message.util.MessageUtil;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.List;
import java.util.Scanner;

public class ServentInitializer implements Runnable {
    @Override
    public void run() {
        try (Socket bootstrapSocket = new Socket(AppConfig.bootstrapIp, AppConfig.bootstrapPort);
             PrintWriter writer = new PrintWriter(bootstrapSocket.getOutputStream());
             Scanner scanner = new Scanner(bootstrapSocket.getInputStream())) {

            writer.println("HAIL " + MessageCodec.encodePeer(AppConfig.myServentInfo));
            writer.flush();

            String line = scanner.hasNextLine() ? scanner.nextLine() : "";
            List<ServentInfo> contacts = MessageCodec.decodeMembers(line);
            for (ServentInfo contact : contacts) {
                AppConfig.marketState.addMember(contact);
            }

            for (ServentInfo contact : contacts) {
                MessageUtil.sendMessage(new BasicMessage(MessageType.JOIN, AppConfig.myServentInfo, contact,
                        MessageCodec.encodePeer(AppConfig.myServentInfo)));
            }
        } catch (IOException e) {
            AppConfig.timestampedErrorPrint("Bootstrap is not available. First start BootstrapServer.");
        }
    }
}





