package app;

import app.AppConfig;
import app.Cancellable;
import servent.message.BasicMessage;
import servent.message.MessageType;
import servent.message.util.MessageUtil;

public class HeartbeatWorker implements Runnable, Cancellable {
    private volatile boolean working = true;

    @Override
    public void run() {
        while (working) {
            for (ServentInfo member : AppConfig.marketState.chordNeighbors()) {
                MessageUtil.sendMessage(new BasicMessage(MessageType.PING, AppConfig.myServentInfo, member, ""));
            }
            AppConfig.marketState.checkFailures();
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    @Override
    public void stop() {
        working = false;
    }
}





