package tp3;

import jade.core.Agent;
import jade.core.AID;

public class AgentPingRefactor extends Agent {
    private AID agentPong;
    
    protected void setup() {
        System.out.println("=== " + getLocalName() + " (Joueur Ping) démarré ===");
        
        // Récupérer l'AID de l'agent Pong
        Object[] args = getArguments();
        if (args != null && args.length > 0) {
            agentPong = new AID((String)args[0], AID.ISLOCALNAME);
            System.out.println("Adversaire trouvé: " + agentPong.getLocalName());
            
            // Ajouter le comportement
            addBehaviour(new PingBehaviour(this, agentPong));
        }
    }
    
    protected void takeDown() {
        System.out.println("[" + getLocalName() + "] Joueur Ping quitte le terrain.");
    }
}