package si.feri.fairshare.balance.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI balanceOpenApi() {
        return new OpenAPI().info(new Info()
                .title("FairShare - Balance Service")
                .version("1.0.0")
                .description("Izračun dolgov, poenostavitev dolgov in poravnave. Avtorica: Liljana Trpkoska."));
    }
}
