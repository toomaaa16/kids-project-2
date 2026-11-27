package cli.command;

import app.*;
import servent.message.BasicMessage;
import servent.message.MessageType;
import servent.message.util.MessageUtil;

public class SubscribeCommand implements CLICommand {
    @Override
    public String commandName() {
        return "subscribe";
    }

    @Override
    public void execute(String args) {
        if (args == null || args.isBlank()) {
            AppConfig.timestampedErrorPrint("Usage: subscribe [ip:port]");
            return;
        }
        ServentInfo publisher = MessageCodec.decodePeer(args.trim());
        AppConfig.marketState.addMember(publisher);
        MessageUtil.sendMessage(new BasicMessage(MessageType.SUBSCRIBE, AppConfig.myServentInfo, publisher, ""));
    }
}






