package pac_Agent;

import jade.core.Agent;

public class SimpleAgent extends Agent {
    
    protected void setup() {
        // Récupérer les arguments passés lors de la création
        Object[] args = getArguments();
        
        if (args != null && args.length > 0) {
            String agentName = (String) args[0];
            System.out.println("- Agent : " + agentName + " est prêt.");
        } else {
            System.out.println("- Agent : " + getLocalName() + " est prêt.");
        }
    }
}