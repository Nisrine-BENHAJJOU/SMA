package tp3;

import jade.core.Agent;
import jade.core.AID;
import jade.lang.acl.ACLMessage;
import jade.core.behaviours.CyclicBehaviour;

public class AgentPing extends Agent {
    private AID agentPong;
    private int compteur = 0;
    private final int MAX_TOURS = 10;
    
    protected void setup() {
        System.out.println("=== " + getLocalName() + " (Joueur Ping) démarré ===");
        
        // Récupérer l'AID de l'agent Pong
        Object[] args = getArguments();
        if (args != null && args.length > 0) {
            agentPong = new AID((String)args[0], AID.ISLOCALNAME);
            System.out.println("Adversaire trouvé: " + agentPong.getLocalName());
        }
        
        // Comportement Cyclique pour gérer la communication
        addBehaviour(new CyclicBehaviour(this) {
            private boolean premierMessageEnvoye = false;
            
            public void action() {
                if (!premierMessageEnvoye) {
                    // Envoyer le premier message "balle"
                    envoyerMessage("balle", null);
                    premierMessageEnvoye = true;
                    compteur++;
                } else {
                    // Recevoir et répondre aux messages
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
                        envoyerMessage(nouveauMessage, msg.getConversationId());
                    } else {
                        // Utiliser block() depuis le Behaviour, pas depuis Agent
                        block(); // Cette méthode est disponible dans Behaviour
                    }
                }
            }
            
            private void envoyerMessage(String contenu, String conversationId) {
                ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
                msg.setSender(getAID());
                msg.addReceiver(agentPong);
                msg.setContent(contenu);
                
                if (conversationId != null) {
                    msg.setConversationId(conversationId);
                } else {
                    msg.setConversationId("ping-pong-" + System.currentTimeMillis());
                }
                
                send(msg);
                System.out.println("[" + getLocalName() + "] ⏩ Envoi à " + agentPong.getLocalName() + 
                                 ": \"" + contenu + "\"");
            }
        });
    }
    
    protected void takeDown() {
        System.out.println("[" + getLocalName() + "] Joueur Ping quitte le terrain.");
        System.out.println("[" + getLocalName() + "] Nombre total d'échanges: " + compteur);
    }
}