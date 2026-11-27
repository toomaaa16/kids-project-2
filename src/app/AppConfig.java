package app;


import java.io.FileInputStream;
import java.io.IOException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Properties;

public class AppConfig {
    public static int chordSize = 64;
    public static ServentInfo myServentInfo;
    public static String bootstrapIp;
    public static int bootstrapPort;
    public static int weakFailureLimit;
    public static int strongFailureLimit;
    public static MarketState marketState;

    public static void timestampedStandardPrint(String message) {
        DateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");
        System.out.println(timeFormat.format(new Date()) + " - " + message);
    }

    public static void timestampedErrorPrint(String message) {
        DateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");
        System.err.println(timeFormat.format(new Date()) + " - " + message);
    }

    public static void readConfig(String configName) {
        Properties properties = new Properties();
        try (FileInputStream fis = new FileInputStream(configName)) {
            properties.load(fis);
        } catch (IOException e) {
            timestampedErrorPrint("Couldn't open properties file: " + configName);
            System.exit(0);
        }

        int port = Integer.parseInt(properties.getProperty("port"));
        String ip = properties.getProperty("ip", "localhost");
        chordSize = Integer.parseInt(properties.getProperty("chord_size", "64"));
        bootstrapIp = properties.getProperty("bs.ip", "localhost");
        bootstrapPort = Integer.parseInt(properties.getProperty("bs.port"));
        weakFailureLimit = Integer.parseInt(properties.getProperty("weak_failure", "4000"));
        strongFailureLimit = Integer.parseInt(properties.getProperty("strong_failure", "10000"));

        myServentInfo = new ServentInfo(ip, port);
        marketState = new MarketState(myServentInfo);
    }

    public static int chordHash(int value) {
        return Math.floorMod(61 * value, chordSize);
    }
}





