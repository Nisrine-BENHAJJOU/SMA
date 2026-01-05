package pac_Agent;

import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentContainer;
import jade.wrapper.AgentController;
import jade.wrapper.StaleProxyException;

public class MainContainer {
    public static void main(String[] args) {
        try {
            // 1. Obtenir l'instance de Runtime JADE
            Runtime rt = Runtime.instance();
            
            // 2. Créer un profil de configuration
            Profile profile = new ProfileImpl();
            profile.setParameter(Profile.MAIN_HOST, "localhost");
            profile.setParameter(Profile.MAIN_PORT, "1099");
            profile.setParameter(Profile.GUI, "true"); // Activer l'interface graphique
            
            // 3. Créer le conteneur principal
            AgentContainer mainContainer = rt.createMainContainer(profile);
            
            System.out.println("=== Démarrage du Main Container ===");
            System.out.println("Conteneur prêt : Main-Container");
            System.out.println("Tous les agents vont être déployés :");
            
            // 4. Créer et démarrer les agents
            deployAgents(mainContainer);
            
            System.out.println("\n=== Déploiement terminé ===");
            System.out.println("Vérifiez l'interface JADE GUI pour voir les agents actifs.");
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private static void deployAgents(AgentContainer container) 
            throws StaleProxyException, InterruptedException {
        
        // Agent 1
        AgentController agent1 = container.createNewAgent(
            "Agent1",                    // Nom de l'agent
            "pac_Agent.SimpleAgent",     // Classe de l'agent
            new Object[]{"Agent1"}       // Paramètres
        );
        agent1.start();
        System.out.println("- Agent1 déployé");
        Thread.sleep(1000); // Pause pour voir les messages séparément
        
        // Agent 2
        AgentController agent2 = container.createNewAgent(
            "Agent2",
            "pac_Agent.SimpleAgent",
            new Object[]{"Agent2"}
        );
        agent2.start();
        System.out.println("- Agent2 déployé");
        Thread.sleep(1000);
        
        // Agent 3
        AgentController agent3 = container.createNewAgent(
            "Agent3",
            "pac_Agent.SimpleAgent",
            new Object[]{"Agent3"}
        );
        agent3.start();
        System.out.println("- Agent3 déployé");
        Thread.sleep(1000);
        
        // FirstAgent (Robot aspirateur)
        AgentController firstAgent = container.createNewAgent(
            "RobotAspirateur",
            "pac_Agent.FirstAgent",
            null
        );
        firstAgent.start();
        System.out.println("- RobotAspirateur déployé");
    }
}