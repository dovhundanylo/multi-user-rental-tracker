package com.service;

import com.domain.Item;
import com.domain.Rental;
import com.domain.User;

public record RentalDetails(Rental rental, Item item, User renter) {
}