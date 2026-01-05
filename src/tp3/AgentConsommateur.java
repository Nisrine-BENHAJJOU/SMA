package tp3;

import jade.core.Agent;
import jade.core.AID;
import jade.lang.acl.ACLMessage;
import jade.core.behaviours.CyclicBehaviour;

public class AgentConsommateur extends Agent {
    private int somme = 0;
    private final int SEUIL = 50;
    
    protected void setup() {
        System.out.println("=== " + getLocalName() + " (Consommateur) démarré ===");
        System.out.println("Je cumule les nombres jusqu'à atteindre le seuil de " + SEUIL);
        
        // Comportement pour recevoir et traiter les messages
        addBehaviour(new CyclicBehaviour(this) {
            public void action() {
                // 1. Attendre un message
                ACLMessage msg = receive();
                
                if (msg != null) {
                    System.out.println("\n[" + getLocalName() + "] Message reçu de " + 
                                     msg.getSender().getLocalName());
                    
                    // 2. Extraire le contenu
                    try {
                        int nombre = Integer.parseInt(msg.getContent());
                        somme += nombre;
                        
                        System.out.println("[" + getLocalName() + "] Nombre reçu: " + nombre);
                        System.out.println("[" + getLocalName() + "] Somme actuelle: " + somme + 
                                         " / " + SEUIL);
                        
                        // 3. Vérifier si le seuil est atteint
                        ACLMessage reponse = msg.createReply();
                        
                        if (somme >= SEUIL) {
                            System.out.println("[" + getLocalName() + "] ✅ Seuil atteint ! " + 
                                             somme + " >= " + SEUIL);
                            reponse.setContent("STOP");
                            reponse.setPerformative(ACLMessage.INFORM);
                            send(reponse);
                            
                            System.out.println("[" + getLocalName() + "] Envoi du signal STOP à " + 
                                             msg.getSender().getLocalName());
                            doDelete(); // Arrêter cet agent
                        } else {
                            // Envoyer CONTINUE pour demander un autre nombre
                            reponse.setContent("CONTINUE");
                            reponse.setPerformative(ACLMessage.INFORM);
                            send(reponse);
                            
                            System.out.println("[" + getLocalName() + "] Envoi CONTINUE à " + 
                                             msg.getSender().getLocalName());
                        }
                        
                    } catch (NumberFormatException e) {
                        System.err.println("[" + getLocalName() + "] Erreur: Message non numérique");
                    }
                } else {
                    block(); // Attendre un message
                }
            }
        });
    }
    
    protected void takeDown() {
        System.out.println("[" + getLocalName() + "] Agent Consommateur terminé.");
        System.out.println("[" + getLocalName() + "] Somme finale: " + somme);
    }
}