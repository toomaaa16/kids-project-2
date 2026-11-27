package cli.command;

import app.*;
import servent.message.BasicMessage;
import servent.message.MessageType;
import servent.message.util.MessageUtil;

public class BuyCommand implements CLICommand {
    @Override
    public String commandName() {
        return "buy";
    }

    @Override
    public void execute(String args) {
        if (args == null) {
            AppConfig.timestampedErrorPrint("Usage: buy [item_id] [quantity]");
            return;
        }
        String[] parts = args.split(" ");
        if (parts.length != 2) {
            AppConfig.timestampedErrorPrint("Usage: buy [item_id] [quantity]");
            return;
        }

        String itemId = parts[0];
        int quantity = Integer.parseInt(parts[1]);

        System.out.println("[MUTEX-REQUEST] item_id:" + itemId);
        AppConfig.marketState.lock(itemId);
        System.out.println("[MUTEX-ACQUIRED]");

        MarketItem item = AppConfig.marketState.getItem(itemId);
        if (item == null || !item.buy(quantity)) {
            System.out.println("[MARKET-BUY-FAIL] item_id:" + itemId + " reason:OUT_OF_STOCK");
        } else {
            System.out.println("[MARKET-BUY-SUCCESS] item_id:" + itemId + " qty_bought:" + quantity +
                    " remaining_qty:" + item.getQuantity());
            for (ServentInfo peer : AppConfig.marketState.otherMembers()) {
                MessageUtil.sendMessageNow(new BasicMessage(MessageType.ITEM_UPDATE, AppConfig.myServentInfo,
                        peer, MessageCodec.encodeItem(item.publicCopy())));
            }
        }

        System.out.println("[MUTEX-RELEASED]");
        AppConfig.marketState.unlock();
    }
}






