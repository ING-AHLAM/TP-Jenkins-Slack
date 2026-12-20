package ma.ensi.slacktp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AppTest {

    @Test
    @DisplayName("greet() salue une personne avec son prénom")
    void greetWithName() {
        assertEquals("Bonjour, Ahlam !", App.greet("  Ahlam  "));
    }

    @Test
    @DisplayName("greet() gère un prénom vide ou null")
    void greetWithBlankName() {
        assertEquals("Bonjour, inconnu !", App.greet("   "));
        assertEquals("Bonjour, inconnu !", App.greet(null));
    }

    @Test
    @DisplayName("buildSummary() formate le résumé du build")
    void buildSummaryNominal() {
        assertEquals("Build #7 | statut=SUCCESS | tests=5", App.buildSummary("7", "SUCCESS", 5));
    }

    @Test
    @DisplayName("buildSummary() applique des valeurs par défaut")
    void buildSummaryDefaults() {
        assertEquals("Build #0 | statut=UNKNOWN | tests=0", App.buildSummary(null, " ", -3));
    }

    @Test
    @DisplayName("Les constantes de l'application sont définies")
    void constantsAreDefined() {
        assertNotNull(App.APP_NAME);
        assertTrue(App.APP_NAME.contains("Slack"));
        assertEquals("1.0.0", App.VERSION);
    }
}
