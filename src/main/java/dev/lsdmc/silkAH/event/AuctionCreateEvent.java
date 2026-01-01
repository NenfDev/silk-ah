package dev.lsdmc.silkAH.event;

import dev.lsdmc.silkAH.model.Listing;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class AuctionCreateEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Listing listing;

    public AuctionCreateEvent(Listing listing) {
        this.listing = listing;
    }

    public Listing getListing() {
        return listing;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
