package backend.spring.melinkbackend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class MeLinkBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(MeLinkBackendApplication.class, args);
    }

}
