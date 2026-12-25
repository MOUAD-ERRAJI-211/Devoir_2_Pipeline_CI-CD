package ma.inpt.registry;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import static org.assertj.core.api.Assertions.assertThat;

/** GET / : message d'accueil, version deployee et lien vers la documentation. */
@SpringBootTest(properties = {"app.seed.enabled=false", "app.version=test-sha"})
@AutoConfigureMockMvc
class RootControllerTest extends ApiTestSupport {

    @Test
    void rootGivesMessageVersionAndDocs() throws Exception {
        Res r = get("/");
        assertThat(r.status()).isEqualTo(200);
        assertThat((String) r.json("$.message")).isEqualTo("ML Model Registry API v2");
        assertThat((String) r.json("$.version")).isEqualTo("test-sha");
        assertThat((String) r.json("$.docs")).isEqualTo("/docs");
    }
}
