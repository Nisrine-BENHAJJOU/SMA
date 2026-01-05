package tp3;

import jade.core.Agent;
import jade.core.AID;
import jade.lang.acl.ACLMessage;
import jade.core.behaviours.CyclicBehaviour;

public class AgentPong extends Agent {
    private int compteur = 0;
    private final int MAX_TOURS = 10;
    
    protected void setup() {
        System.out.println("=== " + getLocalName() + " (Joueur Pong) démarré ===");
        System.out.println("Prêt à recevoir la balle...");
        
        // Comportement Cyclique pour recevoir et renvoyer
        addBehaviour(new CyclicBehaviour(this) {
            public void action() {
                // Attendre un message
                ACLMessage msg = receive();
                
                if (msg != null) {
                    compteur++;
                    System.out.println("\n[" + getLocalName() + "] ⬅️ Réception de " + 
                                     msg.getSender().getLocalName() + ": \"" + msg.getContent() + "\"");
                    
                    if (compteur >= MAX_TOURS) {
                        System.out.println("[" + getLocalName() + "] ✅ " + MAX_TOURS + 
                                         " tours atteints. Fin du jeu.");
                        doDelete();
                        return;
                    }
                    
                    // Préparer la réponse
                    String nouveauMessage = "balle-" + compteur;
                    
                    ACLMessage reponse = msg.createReply();
                    reponse.setContent(nouveauMessage);
                    reponse.setPerformative(ACLMessage.INFORM);
                    
                    send(reponse);
                    System.out.println("[" + getLocalName() + "] ⏩ Renvoi à " + 
                                     msg.getSender().getLocalName() + ": \"" + nouveauMessage + "\"");
                    
                } else {
                    // Utiliser block() depuis le Behaviour
                    block(); // Attendre un message
                }
            }
        });
    }
    
    protected void takeDown() {
        System.out.println("[" + getLocalName() + "] Joueur Pong quitte le terrain.");
        System.out.println("[" + getLocalName() + "] Nombre total d'échanges: " + compteur);
    }
}