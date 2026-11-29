package com.intake.db;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * On first boot, create two seed users:
 *   doctor1 / doctor
 *   compounder1 / compounder
 * Skipped if users already exist.
 */
@Component
public class UserSeeder implements CommandLineRunner {

    private final UserRepository users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UserSeeder(UserRepository users) {
        this.users = users;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) return;
        users.save(new User("doctor1", encoder.encode("doctor"), User.Role.DOCTOR));
        users.save(new User("compounder1", encoder.encode("compounder"), User.Role.COMPOUNDER));
    }
}
