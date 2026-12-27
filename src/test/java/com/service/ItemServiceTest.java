package com.service;

import org.junit.jupiter.api.BeforeEach;

import com.domain.Item;
import com.exceptions.BusinessRuleException;
import com.support.DbTestBase;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;

public class ItemServiceTest extends DbTestBase {

    UserService userService;

    @BeforeEach
    void wireServices() {
        userService = new UserService(userRepo, logger);
    }

}
