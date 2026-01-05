package tp3;

import jade.core.Agent;
import jade.core.AID;
import jade.lang.acl.ACLMessage;
import jade.core.behaviours.CyclicBehaviour;
import java.util.Random;

public class AgentProducteur extends Agent {
    private AID agentB;
    private Random random = new Random();
    
    protected void setup() {
        System.out.println("=== " + getLocalName() + " (Producteur) démarré ===");
        
        Object[] args = getArguments();
        if (args != null && args.length > 0) {
            agentB = new AID((String)args[0], AID.ISLOCALNAME);
            System.out.println("Agent B trouvé: " + agentB.getLocalName());
        }
        
        // Utiliser CyclicBehaviour pour pouvoir utiliser block()
        addBehaviour(new CyclicBehaviour(this) {
            private boolean arreter = false;
            
            public void action() {
                if (arreter) {
                    System.out.println("[" + getLocalName() + "] Arrêt demandé.");
                    doDelete();
                    return;
                }
                
                // Générer un nombre aléatoire
                int nombre = random.nextInt(10) + 1;
                System.out.println("[" + getLocalName() + "] Je génère: " + nombre);
                
                // Envoyer à l'agent B
                ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
                msg.setSender(getAID());
                msg.addReceiver(agentB);
                msg.setContent(String.valueOf(nombre));
                msg.setConversationId("nombres-aleatoires");
                
                send(msg);
                System.out.println("[" + getLocalName() + "] Envoyé à " + 
                                 agentB.getLocalName() + ": " + nombre);
                
                // Attendre la réponse
                ACLMessage reponse = blockingReceive();
                if (reponse != null) {
                    String contenu = reponse.getContent();
                    System.out.println("[" + getLocalName() + "] Réponse: " + contenu);
                    
                    if (contenu.equals("STOP")) {
                        arreter = true;
                    } else if (contenu.equals("CONTINUE")) {
                        // Pas besoin de block() ici, on peut juste continuer
                        // ou ajouter une petite pause
                        try {
                            Thread.sleep(1000);
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }
                    }
                }
            }
        });
    }
    
    protected void takeDown() {
        System.out.println("[" + getLocalName() + "] Agent Producteur terminé.");
    }
}