package dev.lsdmc.silkAH.event;

import dev.lsdmc.silkAH.model.Listing;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

public class AuctionBuyEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Listing listing;
    private final UUID buyer;

    public AuctionBuyEvent(Listing listing, UUID buyer) {
        this.listing = listing;
        this.buyer = buyer;
    }

    public Listing getListing() {
        return listing;
    }

    public UUID getBuyer() {
        return buyer;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
