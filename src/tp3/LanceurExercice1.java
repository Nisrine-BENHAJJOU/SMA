package tp3;

import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentContainer;
import jade.wrapper.AgentController;

public class LanceurExercice1 {
    public static void main(String[] args) {
        try {
            // Démarrer la plateforme JADE
            Runtime rt = Runtime.instance();
            Profile p = new ProfileImpl();
            p.setParameter(Profile.MAIN_HOST, "localhost");
            p.setParameter(Profile.MAIN_PORT, "1099");
            p.setParameter(Profile.GUI, "true");
            
            AgentContainer mainContainer = rt.createMainContainer(p);
            
            System.out.println("=== Exercice 1 : Communication avec seuil ===");
            System.out.println("AgentA → Génère nombres aléatoires");
            System.out.println("AgentB → Cumule jusqu'à 50");
            System.out.println("==============================================\n");
            
            // Créer d'abord l'agent B (Consommateur)
            AgentController agentB = mainContainer.createNewAgent(
                "AgentB",
                "pac_Agent.AgentConsommateur",
                null
            );
            agentB.start();
            
            Thread.sleep(2000); // Laisser le temps à l'agent B de démarrer
            
            // Créer l'agent A (Producteur) en lui passant le nom de l'agent B
            AgentController agentA = mainContainer.createNewAgent(
                "AgentA",
                "pac_Agent.AgentProducteur",
                new Object[]{"AgentB"}
            );
            agentA.start();
            
            System.out.println("\nLes deux agents sont démarrés.");
            System.out.println("Observez la communication dans la console...");
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}