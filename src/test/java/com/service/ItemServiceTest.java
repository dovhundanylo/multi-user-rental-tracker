package com.service;

import org.junit.jupiter.api.BeforeEach;

import com.domain.Item;
import com.exceptions.BusinessRuleException;
import com.support.DbTestBase;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;

public class ItemServiceTest extends DbTestBase {

    private ItemService itemService;

    @BeforeEach
    void wireServices() {
        itemService = new ItemService(itemRepo, rentalRepo);
    }

    @Test
    void shouldCreateItem() {

        int ownerId = createOwner();
        itemService.listItem(ownerId, "Drill", "Cordless drill", 5);

        List<Item> result = itemRepo.getItemByOwnerId(ownerId);
        assertEquals(1, result.size());
    }

    @Test
    void shouldReturnOnlyOwnItems() {

        int ownerId1 = createOwner();
        itemService.listItem(ownerId1, "Drill", "Cordless drill", 5);
        itemService.listItem(ownerId1, "Ladder", "25 m", 5);

        userRepo.createUser("Alex", "password");
        int ownerId2 = userRepo.getUserByUsername("Alex").getId();
        itemService.listItem(ownerId2, "Hammer", "Long Hammer", 3);

        List<Item> result = itemService.inventory(ownerId1);
        assertEquals(2, result.size());

        for (Item item : result) {
            assertEquals(ownerId1, item.getOwner_id());
        }
    }

    @Test
    void shouldReturnOnlyAvailableItemsFromOtherUsers() {

        int currentUserId = createOwner();
        itemService.listItem(currentUserId, "Camera", "", 5);
        itemService.listItem(currentUserId, "Laptop", "", 15);

        userRepo.createUser("Alex", "password");
        int alexId = userRepo.getUserByUsername("Alex").getId();
        itemService.listItem(alexId, "Bicycle", "", 10);
        List<Item> alexItems = itemRepo.getItemByOwnerId(alexId);
        Item bicycle = alexItems.get(0);
        itemRepo.updateItem(bicycle.getItem_id(), "rented");
        itemService.listItem(alexId, "Ladder", "", 3);

        userRepo.createUser("Max", "password");
        int maxId = userRepo.getUserByUsername("Max").getId();
        itemService.listItem(maxId, "Drill", "", 10);
        List<Item> maxItems = itemRepo.getItemByOwnerId(maxId);
        Item drill = maxItems.get(0);
        itemRepo.updateItem(drill.getItem_id(), "unlisted");
        itemService.listItem(maxId, "Hammer", "", 10);

        List<Item> browseListings = itemService.browseListings(currentUserId);

        assertEquals(2, browseListings.size());

        for (Item item : browseListings) {
            assertNotEquals(currentUserId, item.getOwner_id());
            assertEquals("available", item.getStatus());
        }

    }

    @Test
    void shouldRejectDelistingOtherUsersItem() {

        int currentUserId = createOwner();
        itemService.listItem(currentUserId, "Camera", "", 5);

        List<Item> items = itemRepo.getItemByOwnerId(currentUserId);
        Item camera = items.get(0);
        int cameraId = camera.getItem_id();

        userRepo.createUser("Max", "password");
        int maxId = userRepo.getUserByUsername("Max").getId();

        assertThrows(BusinessRuleException.class,
                () -> itemService.delist(maxId, cameraId));

        Item updatedCamera = itemRepo.getItemByItemId(cameraId);
        assertEquals("available", updatedCamera.getStatus());
    }

    @Test
    void shouldRejectRelistingOtherUsersItem() {

        int ownerId = createOwner();
        itemService.listItem(ownerId, "Camera", "", 5);

        List<Item> items = itemRepo.getItemByOwnerId(ownerId);
        Item camera = items.get(0);
        int cameraId = camera.getItem_id();

        itemRepo.updateItem(cameraId, "unlisted");

        userRepo.createUser("Max", "password");
        int maxId = userRepo.getUserByUsername("Max").getId();

        assertThrows(BusinessRuleException.class,
                () -> itemService.relist(maxId, cameraId));

        Item updatedCamera = itemRepo.getItemByItemId(cameraId);
        assertEquals("unlisted", updatedCamera.getStatus());
    }
}
