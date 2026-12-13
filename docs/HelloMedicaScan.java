public class HelloMedicaScan {

    public static void main(String[] args) {
        String version = System.getProperty("java.version");
        long memoireMaxMo = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        int coeurs = Runtime.getRuntime().availableProcessors();

        System.out.println("=== Test de l'environnement Java ===");
        System.out.println("Version de Java  : " + version);
        System.out.println("Memoire max JVM  : " + memoireMaxMo + " Mo");
        System.out.println("Coeurs du CPU    : " + coeurs);

        if (version.startsWith("21")) {
            System.out.println("OK : Java 21 est pret pour Spring Boot.");
        } else {
            System.out.println("ATTENTION : ce n'est pas Java 21.");
        }
    }
}