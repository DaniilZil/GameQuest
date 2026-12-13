package com.example.gamequest;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@OpenAPIDefinition(info = @Info(title = "Game Quest Tracker", version = "1.0",
        description = "Log in with A2, then paste the token into Authorize."))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class GameQuestApplication {

    public static void main(String[] args) {
        SpringApplication.run(GameQuestApplication.class, args);
    }

}
