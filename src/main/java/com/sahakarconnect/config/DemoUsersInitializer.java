
package com.sahakarconnect.config;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.sahakarconnect.entity.Role;
import com.sahakarconnect.entity.User;
import com.sahakarconnect.repository.UserRepository;

@Configuration
@ConditionalOnProperty(
    name = "app.reset-demo-users",
    havingValue = "true"
)
public class DemoUsersInitializer {

    @Bean
    CommandLineRunner createDemoUsers(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            List<User> users = List.of(
                createOrUpdate(
                    userRepository, passwordEncoder,
                    "Customer Account",
                    "customer10@gmail.com",
                    "customer1010",
                    Role.CUSTOMER
                ),
                createOrUpdate(
                    userRepository, passwordEncoder,
                    "Worker Account",
                    "worker20@gmail.com",
                    "Worker2020",
                    Role.WORKER
                ),
                createOrUpdate(
                    userRepository, passwordEncoder,
                    "Society Admin",
                    "societyadmin30@gmail.com",
                    "SocietyAdmin3030",
                    Role.SOCIETY_ADMIN
                ),
                createOrUpdate(
                    userRepository, passwordEncoder,
                    "Federation Admin",
                    "federationadmin40@gmail.com",
                    "FederationAdmin4040",
                    Role.FEDERATION_ADMIN
                )
            );

            userRepository.saveAll(users);

            System.out.println("====================================");
            System.out.println("SAHAKARCONNECT DEMO USERS READY");
            System.out.println("4 ACCOUNTS CREATED/UPDATED");
            System.out.println("====================================");
        };
    }

    private User createOrUpdate(
            UserRepository repository,
            PasswordEncoder encoder,
            String name,
            String email,
            String password,
            Role role) {

        String normalizedEmail = email.trim().toLowerCase();

        User user = repository.findByEmail(normalizedEmail);

        if (user == null) {
            user = new User();
        }

        user.setFullName(name);
        user.setEmail(normalizedEmail);
        user.setPassword(encoder.encode(password));
        user.setRole(role);

        return user;
    }
}
