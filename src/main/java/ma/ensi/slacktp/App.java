package ma.ensi.slacktp;

/**
 * Petite application de démonstration utilisée par le TP
 * "Jenkins - Intégration Slack".
 *
 * <p>Elle ne dépend d'aucune bibliothèque externe : le pipeline Jenkins
 * se charge de la compiler, de la tester, de la packager puis d'envoyer
 * le résultat de la construction sur Slack.</p>
 */
public final class App {

    public static final String APP_NAME = "TP Jenkins - Intégration Slack";
    public static final String VERSION = "1.0.0";

    private App() {
        // Classe utilitaire : pas d'instanciation.
    }

    /**
     * Construit un message de salutation.
     *
     * @param name prénom à saluer (peut être null ou vide)
     * @return le message de salutation
     */
    public static String greet(String name) {
        if (name == null || name.isBlank()) {
            return "Bonjour, inconnu !";
        }
        return "Bonjour, " + name.trim() + " !";
    }

    /**
     * Construit un résumé de construction lisible, affiché dans les logs
     * et repris dans la notification Slack.
     *
     * @param buildNumber numéro du build Jenkins
     * @param status      statut du build (SUCCESS, FAILURE, ...)
     * @param testsPassed nombre de tests réussis
     * @return le résumé formaté
     */
    public static String buildSummary(String buildNumber, String status, int testsPassed) {
        if (buildNumber == null || buildNumber.isBlank()) {
            buildNumber = "0";
        }
        if (status == null || status.isBlank()) {
            status = "UNKNOWN";
        }
        if (testsPassed < 0) {
            testsPassed = 0;
        }
        return "Build #" + buildNumber + " | statut=" + status + " | tests=" + testsPassed;
    }

    public static void main(String[] args) {
        String user = System.getProperty("user.name", "DevOps");
        String summary = buildSummary(
                System.getProperty("build.number", "local"),
                System.getProperty("build.status", "SUCCESS"),
                5);

        System.out.println("==================================================");
        System.out.println(" " + APP_NAME + " v" + VERSION);
        System.out.println(" " + greet(user));
        System.out.println(" " + summary);
        System.out.println(" Ce JAR a été compilé, testé et packagé par Jenkins.");
        System.out.println("==================================================");
    }
}
