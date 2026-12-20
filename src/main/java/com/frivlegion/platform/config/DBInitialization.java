package com.frivlegion.platform.config;
import com.frivlegion.platform.domain.Player;
import com.frivlegion.platform.repository.PlayerRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import jakarta.annotation.PostConstruct;

@Configuration
@Profile({"dev", "test"})
public class DBInitialization {
    @Value("${default-password}")
    String defaultPassword;

    private final Environment environment;
    private final PlayerRepository playerRepository;

    public DBInitialization(Environment environment, PlayerRepository playerRepository) {
        this.environment = environment;
        this.playerRepository = playerRepository;
    }

    @PostConstruct
    public void initializeDatabase() {
        if (!playerRepository.existsByUsername("player")) {
            Player player = new Player();
            player.setUsername("player");
            player.setEmail("player@sample.app");
            player.setRawPassword(defaultPassword);
            player.encodePassword();
            playerRepository.save(player);
        }
        if (!playerRepository.existsByUsername("admin")) {
            Player admin = new Player();
            admin.setUsername("admin");
            admin.setEmail("admin@sample.app");
            admin.setRawPassword(defaultPassword);
            admin.encodePassword();
            admin.setAdmin(true);
            playerRepository.save(admin);
        }
        if (environment.matchesProfiles("test") && !playerRepository.existsByUsername("test")) {
            Player player = new Player();
            player.setUsername("test");
            player.setEmail("test@sample.app");
            player.setRawPassword(defaultPassword);
            player.encodePassword();
            playerRepository.save(player);
        }
    }
}
