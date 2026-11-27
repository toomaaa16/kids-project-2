package cli.command;

import app.*;
import servent.message.BasicMessage;
import servent.message.MessageType;

public class ListItemCommand implements CLICommand {
    @Override
    public String commandName() {
        return "list_item";
    }

    @Override
    public void execute(String args) {
        if (args == null) {
            AppConfig.timestampedErrorPrint("Usage: list_item [item_id] [name] [quantity]");
            return;
        }
        String[] parts = args.split(" ", 3);
        if (parts.length != 3) {
            AppConfig.timestampedErrorPrint("Usage: list_item [item_id] [name] [quantity]");
            return;
        }

        String itemId = parts[0].equals("-") ? AppConfig.marketState.nextItemId() : parts[0];
        String name = parts[1];
        int quantity = Integer.parseInt(parts[2]);
        MarketItem item = AppConfig.marketState.listItem(itemId, name, quantity);

        System.out.println("[MARKET-LIST] item_id:" + item.getItemId() + " name:\"" + item.getName() +
                "\" qty:" + item.getQuantity());

        AppConfig.marketState.broadcast(new BasicMessage(MessageType.ITEM_UPDATE, AppConfig.myServentInfo,
                AppConfig.myServentInfo, MessageCodec.encodeItem(item)));

        AppConfig.marketState.createBackup(item);

        AppConfig.marketState.notifySubscribers(item);
    }
}






