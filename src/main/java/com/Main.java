package com;

import com.exceptions.DatabaseOpenException;
import com.infrastructure.Database;
import com.repository.ItemRepository;
import com.repository.RentalRepository;
import com.repository.UserRepository;
import com.service.ItemService;
import com.service.RentalService;
import com.service.UserService;
import com.transport.Cli;

import java.io.InputStream;
import java.io.PrintStream;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        run(dbUrlFor(args), System.in, System.out);
    }

    static String dbUrlFor(String[] args) {
        return args.length > 0 ? "jdbc:sqlite:" + args[0] : Database.DEFAULT_URL;
    }

    static void run(String dbUrl, InputStream in, PrintStream out) {
        try {
            Database.initSchema(dbUrl);
        } catch (DatabaseOpenException e) {
            out.println("Can't open the database: " + e.getCause().getMessage());
            return;
        }

        var userRepo = new UserRepository(dbUrl);
        var itemRepo = new ItemRepository(dbUrl);
        var rentalRepo = new RentalRepository(dbUrl);

        var userService = new UserService(userRepo);
        var itemService = new ItemService(itemRepo, rentalRepo);
        var rentalService = new RentalService(itemRepo, rentalRepo, userService);

        new Cli(in, out, userService, itemService, rentalService).run();
    }
}