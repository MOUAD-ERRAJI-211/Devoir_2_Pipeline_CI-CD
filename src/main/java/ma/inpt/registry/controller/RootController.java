package ma.inpt.registry.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/** Point d'entree : verifie rapidement que l'API repond et quelle version est deployee. */
@RestController
@Hidden
public class RootController {

    /** Commit d'origine de l'image (variable APP_VERSION fixee au build Docker), "dev" en local. */
    @Value("${app.version:dev}")
    private String version;

    @GetMapping("/")
    public Map<String, String> root() {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("message", "ML Model Registry API v3");
        body.put("version", version);
        body.put("docs", "/docs");
        return body;
    }
}
