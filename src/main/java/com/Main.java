package com;

import com.exceptions.DatabaseOpenException;
import com.infrastructure.*;
import com.repository.ItemRepository;
import com.repository.RentalRepository;
import com.repository.UserRepository;
import com.service.ItemService;
import com.service.RentalService;
import com.service.UserService;
import com.transport.Cli;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        run(dbUrlFor(args), logPath(), System.in, System.out);
    }

    static String dbUrlFor(String[] args) {
        return dbUrlFor(args, System.getenv("DB_PATH"));
    }

    static String dbUrlFor(String[] args, String envDbPath) {
        return args.length > 0 ? "jdbc:sqlite:" + args[0]
                : envDbPath != null && !envDbPath.isBlank() ? "jdbc:sqlite:" + envDbPath : Database.DEFAULT_URL;
    }

    static String logPath() {
        return logPath(System.getenv("LOG_PATH"));
    }

    static String logPath(String envLogPath) {
        return envLogPath != null && !envLogPath.isBlank() ? envLogPath : "app.log";
    }

    static void run(String dbUrl, InputStream in, PrintStream out) {
        run(dbUrl, logPath(), in, out);
    }

    static void run(String dbUrl, String logPath, InputStream in, PrintStream out) {
        Logger logger = new Logger(logPath);
        try {
            Database.initSchema(dbUrl);
            logger.info("db.opened", null);
        } catch (DatabaseOpenException e) {
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("op", "db.open");
            f.put("error", e.getCause().getMessage());
            logger.error("db.open", f);
            out.println("Can't open the database.");
            return;
        }

        var userRepo = new UserRepository(dbUrl, logger);
        var itemRepo = new ItemRepository(dbUrl, logger);
        var rentalRepo = new RentalRepository(dbUrl, logger);

        var userService = new UserService(userRepo, logger);
        var itemService = new ItemService(itemRepo, rentalRepo);
        var rentalService = new RentalService(itemRepo, rentalRepo, userService);

        new Cli(in, out, userService, itemService, rentalService, logger).run();
        logger.info("db.closed", null);
    }
}