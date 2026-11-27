package app;

import java.io.Serializable;

public class MarketItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String itemId;
    private final String name;
    private int quantity;
    private int ownerId;
    private int backupId;
    private boolean backupOnly;

    public MarketItem(String itemId, String name, int quantity, int ownerId, int backupId, boolean backupOnly) {
        this.itemId = itemId;
        this.name = name;
        this.quantity = quantity;
        this.ownerId = ownerId;
        this.backupId = backupId;
        this.backupOnly = backupOnly;
    }

    public synchronized boolean buy(int amount) {
        if (quantity < amount) {
            return false;
        }
        quantity -= amount;
        return true;
    }

    public MarketItem copyAsBackup(int backupId) {
        return new MarketItem(itemId, name, quantity, ownerId, backupId, true);
    }

    public MarketItem publicCopy() {
        return new MarketItem(itemId, name, quantity, ownerId, backupId, false);
    }

    public String getItemId() {
        return itemId;
    }

    public String getName() {
        return name;
    }

    public synchronized int getQuantity() {
        return quantity;
    }

    public synchronized void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(int ownerId) {
        this.ownerId = ownerId;
    }

    public int getBackupId() {
        return backupId;
    }

    public void setBackupId(int backupId) {
        this.backupId = backupId;
    }

    public boolean isBackupOnly() {
        return backupOnly;
    }

    public void setBackupOnly(boolean backupOnly) {
        this.backupOnly = backupOnly;
    }
}





