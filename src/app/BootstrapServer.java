package app;

import app.AppConfig;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class BootstrapServer {
    private volatile boolean working = true;
    private final List<ServentInfo> activeServents = new ArrayList<>();

    private class CLIWorker implements Runnable {
        @Override
        public void run() {
            Scanner sc = new Scanner(System.in);
            while (working && sc.hasNextLine()) {
                String line = sc.nextLine();
                if ("stop".equals(line)) {
                    working = false;
                }
            }
            sc.close();
        }
    }

    public void doBootstrap(int bsPort) {
        new Thread(new CLIWorker()).start();
        try (ServerSocket listenerSocket = new ServerSocket(bsPort)) {
            listenerSocket.setSoTimeout(1000);
            while (working) {
                try (Socket newServentSocket = listenerSocket.accept();
                     Scanner socketScanner = new Scanner(newServentSocket.getInputStream());
                     PrintWriter socketWriter = new PrintWriter(newServentSocket.getOutputStream())) {
                    String message = socketScanner.hasNextLine() ? socketScanner.nextLine() : "";
                    if (message.startsWith("HAIL ")) {
                        ServentInfo newServent = MessageCodec.decodePeer(message.substring(5));
                        socketWriter.println(MessageCodec.encodeMembers(activeServents));
                        socketWriter.flush();
                        if (!activeServents.contains(newServent)) {
                            activeServents.add(newServent);
                        }
                        System.out.println("bootstrap added " + newServent);
                    }
                } catch (SocketTimeoutException ignored) { }
            }
        } catch (IOException e) {
            AppConfig.timestampedErrorPrint("Problem while opening bootstrap socket.");
        }
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            AppConfig.timestampedErrorPrint("Bootstrap started without port argument.");
            return;
        }
        int bsPort = Integer.parseInt(args[0]);
        AppConfig.timestampedStandardPrint("Bootstrap server started on port: " + bsPort);
        new BootstrapServer().doBootstrap(bsPort);
    }
}





