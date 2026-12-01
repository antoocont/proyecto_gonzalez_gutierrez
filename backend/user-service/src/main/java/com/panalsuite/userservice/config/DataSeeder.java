package com.panalsuite.userservice.config;

import com.panalsuite.userservice.model.Role;
import com.panalsuite.userservice.model.User;
import com.panalsuite.userservice.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final String DEMO_PASSWORD = "Demo1234";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        String hash = passwordEncoder.encode(DEMO_PASSWORD);
        userRepository.saveAll(List.of(
                new User("Camila Rojas", "camila.rojas@panalsuite.test", hash, Role.REQUESTER, "Tiendas"),
                new User("Javiera Mora", "javiera.mora@panalsuite.test", hash, Role.REQUESTER, "Farmacia"),
                new User("Diego Fuentes", "diego.fuentes@panalsuite.test", hash, Role.RESOLVER, "Soporte TI"),
                new User("Valentina Soto", "valentina.soto@panalsuite.test", hash, Role.RESOLVER, "Infraestructura"),
                new User("Matías Pizarro", "matias.pizarro@panalsuite.test", hash, Role.SUPERVISOR, "Operaciones")
        ));
    }
}