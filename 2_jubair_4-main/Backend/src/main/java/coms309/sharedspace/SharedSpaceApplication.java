package coms309.sharedspace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EntityScan(basePackages = "coms309.sharedspace.model")
@EnableJpaRepositories(basePackages = "coms309.sharedspace.repository")
public class SharedSpaceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SharedSpaceApplication.class, args);
    }
}
