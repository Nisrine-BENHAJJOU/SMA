package pac_Agent;

import jade.core.Agent;

public class FirstAgent extends Agent {
    
    protected void setup() {
        System.out.println("\n=== FirstAgent ===");
        System.out.println("Bonjour, My name is " + getLocalName());
        System.out.println("Bienvenue dans ce monde intelligent !");
        
        // Attendre 3 secondes avant de se terminer
        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        
        System.out.println("FirstAgent se termine...");
        doDelete(); // Terminer l'agent
    }
}