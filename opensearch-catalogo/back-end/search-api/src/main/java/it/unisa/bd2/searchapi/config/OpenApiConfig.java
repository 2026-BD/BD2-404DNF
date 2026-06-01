package it.unisa.bd2.searchapi.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    /*
     * Configurazione principale della documentazione OpenAPI.
     *
     * Questa classe definisce le informazioni generali mostrate
     * nella pagina Swagger UI, come titolo, descrizione e versione
     * delle API REST del progetto.
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("404DNF Search API")
                        .version("1.0.0")
                        .description(
                                "Documentazione delle API REST del backend Spring Boot " +
                                        "per la ricerca, il recupero, il filtraggio e i suggerimenti " +
                                        "dei prodotti indicizzati tramite OpenSearch."
                        )
                        .contact(new Contact()
                                .name("Team 404DNF")
                        )
                )
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Ambiente locale")
                ));
    }
}