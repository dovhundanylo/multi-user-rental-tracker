package com.service;

import com.domain.Item;
import com.exceptions.BusinessRuleException;
import com.repository.ItemRepository;
import com.repository.RentalRepository;

import java.util.List;

public class ItemService {
    private final ItemRepository items;
    private final RentalRepository rentals;

    public ItemService(ItemRepository items, RentalRepository rentals) {
        this.items = items;
        this.rentals = rentals;
    }

    public void listItem(int ownerId, String name, String description, int costPerDay) {
        String cleanName = Validation.requireText(name, "Item name");
        Validation.requirePositive(costPerDay, "Cost per day");
        String cleanDescription = description == null ? "" : description.trim();
        items.createItem(ownerId, cleanName, cleanDescription, costPerDay);
    }

    public List<Item> inventory(int ownerId) {
        return items.getItemByOwnerId(ownerId);
    }

    public List<Item> browseListings(int currentuserId) {
        return items.browseListings(currentuserId);
    }

    public Item getItem(int itemId) {
        return items.getItemByItemId(itemId);
    }

    private void requireOwnership(int ownerId, int currentuserId) {
        if (ownerId != currentuserId) {
            throw new BusinessRuleException("Only the owner can modify this item");
        }
    }

    public void delist(int currentuserId, int itemId) {
        Item item = items.getItemByItemId(itemId);
        int ownerId = item.getOwner_id();

        requireOwnership(ownerId, currentuserId);

        ItemStatus.fromDb(item.getStatus()).requireMoveTo(ItemStatus.UNLISTED);
        items.updateItem(itemId, ItemStatus.UNLISTED.getDbValue());
    }

    public void relist(int currentUserId, int itemId) {

        Item item = items.getItemByItemId(itemId);
        int ownerId = item.getOwner_id();
        requireOwnership(ownerId, currentUserId);

        ItemStatus current = ItemStatus.fromDb(item.getStatus());

        if (current != ItemStatus.UNLISTED) {
            throw new BusinessRuleException("Only unlisted items can be relisted");
        }

        boolean stillOut = rentals.getRentalByItemId(itemId).stream()
                .anyMatch(r -> RentalStatus.ACTIVE.getDbValue().equals(r.getStatus()));

        if (stillOut) {
            throw new BusinessRuleException("Item is still out on a rental, confirm its return first");
        }

        current.requireMoveTo(ItemStatus.AVAILABLE);
        items.updateItem(itemId, ItemStatus.AVAILABLE.getDbValue());
    }
}