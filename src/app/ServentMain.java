package app;

import app.AppConfig;
import cli.CLIParser;
import servent.SimpleServentListener;

public class ServentMain {
    public static void main(String[] args) {
        if (args.length != 1) {
            AppConfig.timestampedErrorPrint("Please provide config file.");
            return;
        }

        AppConfig.readConfig(args[0]);
        AppConfig.timestampedStandardPrint("Starting servent " + AppConfig.myServentInfo);

        SimpleServentListener listener = new SimpleServentListener();
        HeartbeatWorker heartbeatWorker = new HeartbeatWorker();

        new Thread(listener).start();
        new Thread(new ServentInitializer()).start();
        new Thread(heartbeatWorker).start();
        new Thread(new CLIParser(listener, heartbeatWorker)).start();
    }
}





