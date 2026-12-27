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

    public List<Item> availableItems(int ownerId) {
        return inventory(ownerId).stream()
                .filter(item -> ItemStatus.AVAILABLE.getDbValue().equals(item.getStatus()))
                .toList();
    }

    public Item getItem(int itemId) {
        return items.getItemByItemId(itemId);
    }

    public void delist(int itemId) {
        Item item = items.getItemByItemId(itemId);
        ItemStatus.fromDb(item.getStatus()).requireMoveTo(ItemStatus.UNLISTED);
        items.updateItem(itemId, ItemStatus.UNLISTED.getDbValue());
    }

    public void relist(int itemId) {
        Item item = items.getItemByItemId(itemId);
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

    public List<Item> browseListings(int userId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void delist(int userId, int itemId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void relist(int userId, int itemId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}

