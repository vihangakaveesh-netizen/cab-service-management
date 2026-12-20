package com.cabservice.config;

import com.cabservice.domain.AppUser;
import com.cabservice.domain.Driver;
import com.cabservice.domain.Role;
import com.cabservice.domain.VehicleType;
import com.cabservice.repository.DriverRepository;
import com.cabservice.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds demo users and four drivers around Colombo on first start (idempotent). */
@Component
public class DemoDataSeeder implements ApplicationRunner {

    public static final String CUSTOMER_EMAIL = "demo.customer@cabservice.demo";
    public static final String DISPATCHER_EMAIL = "demo.dispatcher@cabservice.demo";
    public static final String ADMIN_EMAIL = "demo.admin@cabservice.demo";

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository users;
    private final DriverRepository drivers;
    private final PasswordEncoder encoder;
    private final boolean enabled;
    private final String demoPassword;

    public DemoDataSeeder(UserRepository users, DriverRepository drivers, PasswordEncoder encoder,
                          @Value("${app.seed-demo-data:true}") boolean enabled,
                          @Value("${app.demo-password}") String demoPassword) {
        this.users = users;
        this.drivers = drivers;
        this.encoder = encoder;
        this.enabled = enabled;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        seedUser(CUSTOMER_EMAIL, "Demo Customer", Role.CUSTOMER);
        seedUser(DISPATCHER_EMAIL, "Demo Dispatcher", Role.DISPATCHER);
        seedUser(ADMIN_EMAIL, "Demo Admin", Role.ADMIN);

        if (drivers.count() == 0) {
            drivers.save(new Driver("Kamal Perera", VehicleType.CAR, "CAB-1001", 6.9300, 79.8500));
            drivers.save(new Driver("Nimal Silva", VehicleType.CAR, "CAB-1002", 6.8500, 79.9000));
            drivers.save(new Driver("Sunil Fernando", VehicleType.TUKTUK, "TUK-2001", 6.9100, 79.8700));
            drivers.save(new Driver("Ruwan Jayasinghe", VehicleType.VAN, "VAN-3001", 6.9500, 79.8800));
            log.info("Seeded 4 demo drivers");
        }
    }

    private void seedUser(String email, String fullName, Role role) {
        if (!users.existsByEmail(email)) {
            users.save(new AppUser(email, encoder.encode(demoPassword), fullName, role));
            log.info("Seeded demo user {}", email);
        }
    }
}
