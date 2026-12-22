package com.krikbuzz.common;

import com.krikbuzz.auth.Role;
import com.krikbuzz.auth.User;
import com.krikbuzz.auth.UserRepository;
import com.krikbuzz.match.Match;
import com.krikbuzz.match.MatchRepository;
import com.krikbuzz.match.MatchStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final MatchRepository matchRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminName;
    private final String fanEmail;
    private final String fanPassword;
    private final String fanName;

    public DataInitializer(
            UserRepository userRepository,
            MatchRepository matchRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.admin-email:admin@krikbuzz.local}") String adminEmail,
            @Value("${app.seed.admin-password:Admin@123}") String adminPassword,
            @Value("${app.seed.admin-name:Match Admin}") String adminName,
            @Value("${app.seed.fan-email:fan@krikbuzz.local}") String fanEmail,
            @Value("${app.seed.fan-password:Fan@123}") String fanPassword,
            @Value("${app.seed.fan-name:Cricket Fan}") String fanName
    ) {
        this.userRepository = userRepository;
        this.matchRepository = matchRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminName = adminName;
        this.fanEmail = fanEmail;
        this.fanPassword = fanPassword;
        this.fanName = fanName;
    }

    @Override
    public void run(String... args) {
        if (!userRepository.existsByEmailIgnoreCase(adminEmail)) {
            userRepository.save(new User(
                    adminEmail,
                    passwordEncoder.encode(adminPassword),
                    adminName,
                    Role.ADMIN
            ));
        }
        if (!userRepository.existsByEmailIgnoreCase(fanEmail)) {
            userRepository.save(new User(
                    fanEmail,
                    passwordEncoder.encode(fanPassword),
                    fanName,
                    Role.FAN
            ));
        }
        if (matchRepository.count() == 0) {
            matchRepository.save(new Match("IND", "AUS", "Wankhede Stadium, Mumbai", 5, MatchStatus.LIVE));
            matchRepository.save(new Match("MI", "CSK", "M. A. Chidambaram Stadium, Chennai", 5, MatchStatus.UPCOMING));
        }
    }
}
