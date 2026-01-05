package tp4;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.gui.GuiAgent;
import jade.gui.GuiEvent;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class AgentClient extends GuiAgent {
    private ClientGUI gui;
    
    @Override
    protected void setup() {
        // Créer l'interface graphique
        gui = new ClientGUI(this);
        gui.display();
        
        // Enregistrement dans le DF
        enregistrerDansDF();
        
        System.out.println("Agent Client " + getAID().getName() + " prêt.");
        
        addBehaviour(new CyclicBehaviour() {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.INFORM);
                ACLMessage reply = receive(mt);
                if (reply != null) {
                    gui.afficherMessage("Réçu de " + reply.getSender().getLocalName() + ": " + reply.getContent());
                } else {
                    block();
                }
            }
        });
    }
    
    private void enregistrerDansDF() {
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("client-consommateur");
        sd.setName(getLocalName());
        dfd.addServices(sd);
        
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
    }
    
    @Override
    protected void onGuiEvent(GuiEvent evt) {
        if (evt.getType() == 1) {
            String nomProduit = (String) evt.getParameter(0);
            gui.afficherMessage("Demande d'achat pour: " + nomProduit);
            
            // Envoyer la demande à l'agent acheteur
            ACLMessage message = new ACLMessage(ACLMessage.REQUEST);
            message.addReceiver(new jade.core.AID("Acheteur", jade.core.AID.ISLOCALNAME));
            message.setContent(nomProduit);
            send(message);
        }
    }
    
    @Override
    protected void takeDown() {
        try {
            DFService.deregister(this);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
        gui.dispose();
        System.out.println("Agent Client " + getAID().getName() + " terminé.");
    }
}

class ClientGUI extends JFrame {
    private AgentClient agent;
    private JTextArea logArea;
    private JTextField productField;
    
    public ClientGUI(AgentClient a) {
        super("Client - Consommateur");
        this.agent = a;
        
        initComponents();
    }
    
    private void initComponents() {
        setLayout(new BorderLayout());
        setSize(500, 400);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        
        // Panel de saisie
        JPanel inputPanel = new JPanel(new FlowLayout());
        JLabel label = new JLabel("Produit artisanal:");
        productField = new JTextField(20);
        productField.setToolTipText("Ex: Vase, Tapis, Poterie, Bijou, Meuble");
        JButton acheterButton = new JButton("Acheter");
        
        acheterButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String produit = productField.getText().trim();
                if (!produit.isEmpty()) {
                    jade.gui.GuiEvent evt = new jade.gui.GuiEvent(this, 1);
                    evt.addParameter(produit);
                    agent.onGuiEvent(evt);
                    productField.setText("");
                }
            }
        });
        
        inputPanel.add(label);
        inputPanel.add(productField);
        inputPanel.add(acheterButton);
        
        // Zone de log
        logArea = new JTextArea(15, 40);
        logArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(logArea);
        
        add(inputPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
    }
    
    public void afficherMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append("[" + new java.util.Date() + "] " + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
    
    public void display() {
        setVisible(true);
    }
}