package tp3;

import jade.core.Agent;
import jade.core.AID;
import jade.lang.acl.ACLMessage;
import jade.core.behaviours.Behaviour;

public class PingBehaviour extends Behaviour {
    private AgentPingRefactor agent;
    private AID agentPong;
    private boolean premierMessageEnvoye = false;
    private int compteur = 0;
    private final int MAX_TOURS = 10;
    private boolean termine = false;
    
    public PingBehaviour(AgentPingRefactor agentPingRefactor, AID agentPong) {
        super(agentPingRefactor);
        this.agent = agentPingRefactor;
        this.agentPong = agentPong;
    }
    
    public void action() {
        if (!premierMessageEnvoye) {
            // Premier message
            envoyerMessage("balle");
            premierMessageEnvoye = true;
            compteur++;
        } else {
            // Recevoir un message
            ACLMessage msg = agent.receive();
            if (msg != null) {
                compteur++;
                System.out.println("\n[" + agent.getLocalName() + "] ⬅️ Réception de " + 
                                 msg.getSender().getLocalName() + ": \"" + msg.getContent() + "\"");
                
                if (compteur >= MAX_TOURS) {
                    System.out.println("[" + agent.getLocalName() + "] ✅ " + MAX_TOURS + 
                                     " tours atteints.");
                    termine = true;
                } else {
                    // Répondre
                    envoyerMessage("balle-" + compteur);
                }
            } else {
                block(); // OK ici car dans Behaviour
            }
        }
    }
    
    private void envoyerMessage(String contenu) {
        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        msg.setSender(agent.getAID());
        msg.addReceiver(agentPong);
        msg.setContent(contenu);
        msg.setConversationId("ping-pong-game");
        
        agent.send(msg);
        System.out.println("[" + agent.getLocalName() + "] ⏩ Envoi à " + 
                         agentPong.getLocalName() + ": \"" + contenu + "\"");
    }
    
    public boolean done() {
        return termine;
    }
    
    public int onEnd() {
        agent.doDelete();
        return super.onEnd();
    }
}