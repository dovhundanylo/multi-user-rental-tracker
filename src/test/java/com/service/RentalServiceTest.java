package com.service;

import com.domain.Item;
import com.domain.Rental;
import com.exceptions.BusinessRuleException;
import com.support.DbTestBase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class RentalServiceTest extends DbTestBase {

    private UserService userService;
    private ItemService itemService;
    private RentalService rentalService;

    @BeforeEach
    void wireServices() {
        userService = new UserService(userRepo, logger);
        itemService = new ItemService(itemRepo, rentalRepo);
        rentalService = new RentalService(itemRepo, rentalRepo, userService);
    }

    @Test
    void shouldRentOtherUsersItem() {

        int ownerId = createOwner();

        userRepo.createUser("Max", "password");
        int maxId = userRepo.getUserByUsername("Max").getId();

        itemService.listItem(ownerId, "Bicycle", "", 10);

        Item bicycle = itemRepo.getItemByOwnerId(ownerId).get(0);
        int bicycleId = bicycle.getItem_id();

        rentalService.rent(maxId, bicycleId, 5);

        List<Rental> result = rentalRepo.getRentalByItemId(bicycleId);

        assertEquals(1, result.size());
        assertEquals(maxId, result.get(0).getRenter_id());
        assertEquals("rented", itemRepo.getItemByItemId(bicycleId).getStatus());
    }

    @Test
    void shouldRejectRentingOwnItem() {

        int ownerId = createOwner();

        itemService.listItem(ownerId, "Bicycle", "", 10);

        Item bicycle = itemRepo.getItemByOwnerId(ownerId).get(0);
        int bicycleId = bicycle.getItem_id();

        assertThrows(BusinessRuleException.class,
                () -> rentalService.rent(ownerId, bicycleId, 5));

        assertEquals(0, rentalRepo.getRentalByItemId(bicycleId).size());
        assertEquals("available", itemRepo.getItemByItemId(bicycleId).getStatus());
    }

    @Test
    void shouldRejectReturnConfirmationByRenter() {

        int ownerId = createOwner();

        userRepo.createUser("Max", "password");
        int maxId = userRepo.getUserByUsername("Max").getId();

        itemService.listItem(ownerId, "Bicycle", "", 10);

        Item bicycle = itemRepo.getItemByOwnerId(ownerId).get(0);
        int bicycleId = bicycle.getItem_id();

        rentalService.rent(maxId, bicycleId, 5);

        Rental rental = rentalRepo.getRentalByItemId(bicycleId).get(0);
        int rentalId = rental.getRental_id();

        assertThrows(BusinessRuleException.class,
                () -> rentalService.confirmReturn(maxId, rentalId));

        assertEquals("active", rentalRepo.getRentalByRentalId(rentalId).getStatus());
        assertEquals("rented", itemRepo.getItemByItemId(bicycleId).getStatus());
    }
}