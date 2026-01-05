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

public class AgentVendeur extends GuiAgent {
    private VendeurGUI gui;
    private String objetAVendre = "";
    private double prixMinimum = 0.0;
    
    @Override
    protected void setup() {
        // Créer l'interface graphique
        gui = new VendeurGUI(this);
        gui.display();
        
        // Enregistrement dans le DF
        enregistrerDansDF();
        
        System.out.println("🎨 Agent Vendeur " + getAID().getName() + " prêt.");
        
        // Comportement pour recevoir les résultats du commissaire
        addBehaviour(new CyclicBehaviour() {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.INFORM);
                ACLMessage msg = receive(mt);
                if (msg != null) {
                    traiterResultatEnchere(msg);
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
        sd.setType("vendeur-artisanal");
        sd.setName(getLocalName());
        dfd.addServices(sd);
        
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
    }
    
    private void traiterResultatEnchere(ACLMessage msg) {
        String resultat = msg.getContent();
        gui.afficherMessage("📨 Résultat reçu du commissaire:");
        gui.afficherMessage("   " + resultat);
        
        // Désactiver le bouton de nouvelle enchère
        gui.enableNouvelleEnchere();
    }
    
    @Override
    protected void onGuiEvent(GuiEvent evt) {
        if (evt.getType() == 1) {
            // Récupérer les informations de l'enchère
            objetAVendre = (String) evt.getParameter(0);
            prixMinimum = (Double) evt.getParameter(1);
            int nbTours = (Integer) evt.getParameter(2);
            
            gui.afficherMessage("🚀 Lancement d'une enchère à " + nbTours + " tours");
            gui.afficherMessage("🖼️  Objet: " + objetAVendre);
            gui.afficherMessage("💰 Prix minimum: " + prixMinimum + "€");
            
            // Rechercher le commissaire-priseur
            rechercherCommissaire(nbTours);
        } else if (evt.getType() == 2) {
            // Nouvelle enchère
            gui.resetPourNouvelleEnchere();
        }
    }
    
    private void rechercherCommissaire(int nbTours) {
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType("commissaire-priseur");
        template.addServices(sd);
        
        try {
            DFAgentDescription[] result = DFService.search(this, template);
            if (result.length > 0) {
                gui.afficherMessage("🏛️  Commissaire-priseur trouvé: " + result[0].getName().getLocalName());
                lancerEnchere(result[0].getName(), nbTours);
            } else {
                gui.afficherMessage("❌ Aucun commissaire-priseur disponible");
            }
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
    }
    
    private void lancerEnchere(jade.core.AID commissaireAID, int nbTours) {
        ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
        msg.addReceiver(commissaireAID);
        msg.setContent(objetAVendre + "|" + prixMinimum + "|" + nbTours);
        msg.setConversationId("lancement-enchere");
        send(msg);
        
        gui.afficherMessage("📤 Demande d'enchère envoyée au commissaire-priseur");
        gui.disableLancerButton();
    }
    
    @Override
    protected void takeDown() {
        try {
            DFService.deregister(this);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
        gui.dispose();
        System.out.println("👋 Agent Vendeur " + getAID().getName() + " terminé.");
    }
}

class VendeurGUI extends JFrame {
    private AgentVendeur agent;
    private JTextArea logArea;
    private JTextField objetField;
    private JTextField prixMinField;
    private JSpinner toursSpinner;
    private JButton lancerButton;
    private JButton nouvelleEnchereButton;
    
    public VendeurGUI(AgentVendeur a) {
        super("🎨 Vendeur - " + a.getLocalName());
        this.agent = a;
        
        initComponents();
    }
    
    private void initComponents() {
        setLayout(new BorderLayout());
        setSize(650, 500);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        
        // Panel de configuration
        JPanel configPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        configPanel.setBorder(BorderFactory.createTitledBorder("⚙️ Configuration de l'enchère"));
        configPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder("⚙️ Configuration de l'enchère"),
            BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        
        configPanel.add(new JLabel("🖼️ Objet artisanal:"));
        objetField = new JTextField();
        objetField.setToolTipText("Ex: Vase ancien, Tapis berbère, Poterie, Tableau...");
        configPanel.add(objetField);
        
        configPanel.add(new JLabel("💰 Prix minimum (€):"));
        prixMinField = new JTextField();
        prixMinField.setText("300");
        configPanel.add(prixMinField);
        
        configPanel.add(new JLabel("🔄 Nombre de tours:"));
        SpinnerNumberModel spinnerModel = new SpinnerNumberModel(3, 1, 10, 1);
        toursSpinner = new JSpinner(spinnerModel);
        configPanel.add(toursSpinner);
        
        configPanel.add(new JLabel(""));
        lancerButton = new JButton("🚀 Lancer l'enchère");
        lancerButton.setFont(new Font("Arial", Font.BOLD, 12));
        lancerButton.setBackground(new Color(50, 150, 50));
        lancerButton.setForeground(Color.WHITE);
        configPanel.add(lancerButton);
        
        // Panel de boutons
        JPanel buttonPanel = new JPanel(new FlowLayout());
        nouvelleEnchereButton = new JButton("🔄 Nouvelle enchère");
        nouvelleEnchereButton.setEnabled(false);
        nouvelleEnchereButton.setBackground(new Color(70, 130, 180));
        nouvelleEnchereButton.setForeground(Color.WHITE);
        buttonPanel.add(nouvelleEnchereButton);
        
        // Zone de log
        logArea = new JTextArea(15, 50);
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(logArea);
        
        // Listeners
        lancerButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    String objet = objetField.getText().trim();
                    double prixMin = Double.parseDouble(prixMinField.getText());
                    int nbTours = (Integer) toursSpinner.getValue();
                    
                    if (objet.isEmpty()) {
                        JOptionPane.showMessageDialog(VendeurGUI.this, 
                            "Veuillez saisir un objet", "Erreur", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    
                    if (prixMin <= 0) {
                        JOptionPane.showMessageDialog(VendeurGUI.this, 
                            "Le prix minimum doit être positif", "Erreur", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    
                    jade.gui.GuiEvent evt = new jade.gui.GuiEvent(this, 1);
                    evt.addParameter(objet);
                    evt.addParameter(prixMin);
                    evt.addParameter(nbTours);
                    agent.onGuiEvent(evt);
                    
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(VendeurGUI.this, 
                        "Prix minimum invalide", "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        
        nouvelleEnchereButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                jade.gui.GuiEvent evt = new jade.gui.GuiEvent(this, 2);
                agent.onGuiEvent(evt);
            }
        });
        
        // Organisation des panels
        JPanel northPanel = new JPanel(new BorderLayout());
        northPanel.add(configPanel, BorderLayout.CENTER);
        northPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        add(northPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
    }
    
    public void afficherMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append("[" + new java.util.Date().toString().split(" ")[3] + "] " + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
    
    public void disableLancerButton() {
        lancerButton.setEnabled(false);
        lancerButton.setBackground(Color.GRAY);
    }
    
    public void enableNouvelleEnchere() {
        nouvelleEnchereButton.setEnabled(true);
    }
    
    public void resetPourNouvelleEnchere() {
        objetField.setText("");
        prixMinField.setText("300");
        toursSpinner.setValue(3);
        lancerButton.setEnabled(true);
        lancerButton.setBackground(new Color(50, 150, 50));
        nouvelleEnchereButton.setEnabled(false);
        logArea.setText("");
        afficherMessage("🔄 Prêt pour une nouvelle enchère...");
    }
    
    public void display() {
        setVisible(true);
    }
}