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
import java.util.*;

public class AgentAcheteur extends GuiAgent {
    private AcheteurGUI gui;
    private String nomAcheteur;
    private double budget;
    private String strategie;
    private Random random = new Random();
    private double derniereMeilleureOffre = 0.0;
    private int tourActuel = 0;
    
    @Override
    protected void setup() {
        // Récupérer les arguments
        Object[] args = getArguments();
        if (args != null && args.length >= 3) {
            nomAcheteur = (String) args[0];
            budget = (Double) args[1];
            strategie = (String) args[2];
        } else {
            nomAcheteur = getLocalName();
            budget = 1000.0;
            strategie = "neutre";
        }
        
        // Créer l'interface graphique
        gui = new AcheteurGUI(this, nomAcheteur, budget, strategie);
        gui.display();
        
        // Enregistrement dans le DF
        enregistrerDansDF();
        
        System.out.println("👤 Agent Acheteur " + nomAcheteur + " prêt.");
        System.out.println("💰 Budget: " + budget + "€, Stratégie: " + strategie);
        
        // Comportement pour recevoir les CFP du commissaire
        addBehaviour(new CyclicBehaviour() {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.CFP);
                ACLMessage msg = receive(mt);
                if (msg != null) {
                    traiterCFP(msg);
                } else {
                    block();
                }
            }
        });
        
        // Comportement pour recevoir les annonces
        addBehaviour(new CyclicBehaviour() {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.INFORM);
                ACLMessage msg = receive(mt);
                if (msg != null && msg.getContent().startsWith("ANNOUNCE")) {
                    traiterAnnonce(msg);
                } else {
                    block();
                }
            }
        });
        
        // Comportement pour recevoir les acceptations
        addBehaviour(new CyclicBehaviour() {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.ACCEPT_PROPOSAL);
                ACLMessage msg = receive(mt);
                if (msg != null) {
                    traiterAcceptation(msg);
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
        sd.setType("acheteur");
        sd.setName(getLocalName());
        dfd.addServices(sd);
        
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
    }
    
    private void traiterCFP(ACLMessage msg) {
        String content = msg.getContent();
        String[] parts = content.split("\\|");
        
        if (parts.length >= 5) {
            String objet = parts[0];
            double prixMin = Double.parseDouble(parts[1]);
            tourActuel = Integer.parseInt(parts[2]);
            int toursMax = Integer.parseInt(parts[3]);
            double meilleureOffreActuelle = Double.parseDouble(parts[4]);
            
            gui.afficherMessage("📩 Tour " + tourActuel + "/" + toursMax);
            gui.afficherMessage("   Objet: " + objet);
            gui.afficherMessage("   Prix min: " + prixMin + "€");
            gui.afficherMessage("   Meilleure offre connue: " + 
                               (meilleureOffreActuelle > 0 ? meilleureOffreActuelle + "€" : "Aucune"));
            
            // Calculer une offre selon la stratégie et le tour
            double offre = calculerOffreMultiTours(objet, prixMin, tourActuel, toursMax, meilleureOffreActuelle);
            
            if (offre > budget) {
                gui.afficherMessage("❌ Budget insuffisant (" + budget + "€) - ABANDON");
                refuserEnchere(msg);
            } else if (offre < prixMin) {
                gui.afficherMessage("❌ Offre inférieure au prix minimum - ABANDON");
                refuserEnchere(msg);
            } else {
                gui.afficherMessage("💰 Proposition: " + offre + "€");
                proposerOffre(msg, offre);
            }
        }
    }
    
    private double calculerOffreMultiTours(String objet, double prixMin, int tour, int toursMax, double meilleureOffreActuelle) {
        double offreBase = prixMin;
        
        // Ajuster selon la stratégie et le tour
        switch (strategie.toLowerCase()) {
            case "agressif":
                // Augmentation agressive à chaque tour
                if (tour == 1) {
                    offreBase = prixMin * (1.3 + random.nextDouble() * 0.3); // 30-60% au-dessus
                } else if (meilleureOffreActuelle > 0) {
                    // Surenchérir de 10-20% sur la meilleure offre
                    offreBase = meilleureOffreActuelle * (1.1 + random.nextDouble() * 0.1);
                } else {
                    offreBase = prixMin * (1.4 + random.nextDouble() * 0.3);
                }
                // Dernier tour: aller au maximum
                if (tour == toursMax) {
                    offreBase = Math.min(offreBase * 1.2, budget * 0.95);
                }
                break;
                
            case "prudent":
                // Augmentation progressive
                if (tour == 1) {
                    offreBase = prixMin * (1.1 + random.nextDouble() * 0.2); // 10-30% au-dessus
                } else if (meilleureOffreActuelle > 0) {
                    // Surenchérir légèrement (5-10%)
                    offreBase = meilleureOffreActuelle * (1.05 + random.nextDouble() * 0.05);
                }
                // Ne jamais dépasser 70% du budget
                offreBase = Math.min(offreBase, budget * 0.7);
                break;
                
            case "opportuniste":
                // Offre basse au début, augmente si nécessaire
                if (tour == 1) {
                    offreBase = prixMin * (1.0 + random.nextDouble() * 0.1); // 0-10% au-dessus
                } else if (meilleureOffreActuelle > 0 && tour < toursMax) {
                    // Attendre le dernier tour pour surenchérir
                    offreBase = meilleureOffreActuelle * (0.95 + random.nextDouble() * 0.05);
                } else if (tour == toursMax) {
                    // Dernier tour: surenchérir de 5-15%
                    offreBase = meilleureOffreActuelle * (1.05 + random.nextDouble() * 0.1);
                }
                break;
                
            case "aleatoire":
                // Comportement imprévisible
                double variation = 0.8 + random.nextDouble() * 0.6; // 80-140% du prix min/meilleure offre
                if (meilleureOffreActuelle > 0) {
                    offreBase = meilleureOffreActuelle * variation;
                } else {
                    offreBase = prixMin * variation;
                }
                break;
                
            default: // neutre
                if (meilleureOffreActuelle > 0) {
                    offreBase = meilleureOffreActuelle * (1.08 + random.nextDouble() * 0.07); // 8-15% au-dessus
                } else {
                    offreBase = prixMin * (1.2 + random.nextDouble() * 0.2); // 20-40% au-dessus
                }
        }
        
        // Arrondir à l'entier le plus proche
        offreBase = Math.round(offreBase);
        
        // Limiter par le budget
        return Math.min(offreBase, budget * 0.95);
    }
    
    private void traiterAnnonce(ACLMessage msg) {
        String content = msg.getContent();
        String[] parts = content.split("\\|");
        
        if (parts.length >= 3 && parts[0].equals("ANNOUNCE")) {
            double meilleureOffre = Double.parseDouble(parts[2]);
            derniereMeilleureOffre = meilleureOffre;
            
            gui.afficherMessage("📢 Annonce: Meilleure offre du tour précédent: " + meilleureOffre + "€");
        }
    }
    
    private void proposerOffre(ACLMessage cfp, double offre) {
        ACLMessage propose = cfp.createReply();
        propose.setPerformative(ACLMessage.PROPOSE);
        propose.setContent(String.valueOf(offre));
        send(propose);
    }
    
    private void refuserEnchere(ACLMessage cfp) {
        ACLMessage refuse = cfp.createReply();
        refuse.setPerformative(ACLMessage.REFUSE);
        send(refuse);
    }
    
    private void traiterAcceptation(ACLMessage msg) {
        String content = msg.getContent();
        String[] parts = content.split("\\|");
        
        gui.afficherMessage("\n=================================");
        gui.afficherMessage("🏆 FÉLICITATIONS! VOUS AVEZ GAGNÉ!");
        gui.afficherMessage("   Objet: " + parts[0]);
        gui.afficherMessage("   Prix: " + parts[1] + "€");
        gui.afficherMessage("   Tour: " + parts[2]);
        gui.afficherMessage("=================================");
        
        // Confirmer l'achat
        ACLMessage confirm = msg.createReply();
        confirm.setPerformative(ACLMessage.CONFIRM);
        confirm.setContent("Achat confirmé par " + nomAcheteur);
        send(confirm);
    }
    
    @Override
    protected void onGuiEvent(GuiEvent evt) {
        // Gestion des événements GUI
    }
    
    @Override
    protected void takeDown() {
        try {
            DFService.deregister(this);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
        gui.dispose();
        System.out.println("👋 Agent Acheteur " + nomAcheteur + " terminé.");
    }
}

class AcheteurGUI extends JFrame {
    private AgentAcheteur agent;
    private JTextArea logArea;
    private String nom;
    private double budget;
    private String strategie;
    
    public AcheteurGUI(AgentAcheteur a, String nom, double budget, String strategie) {
        super("👤 Acheteur - " + nom);
        this.agent = a;
        this.nom = nom;
        this.budget = budget;
        this.strategie = strategie;
        
        initComponents();
    }
    
    private void initComponents() {
        setLayout(new BorderLayout());
        setSize(600, 450);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        
        // Panel d'information
        JPanel infoPanel = new JPanel(new GridLayout(4, 1, 5, 5));
        infoPanel.setBorder(BorderFactory.createTitledBorder("📋 Profil de l'acheteur"));
        
        JLabel labelNom = new JLabel("👤 Nom: " + nom);
        labelNom.setFont(new Font("Arial", Font.BOLD, 14));
        
        JLabel labelBudget = new JLabel("💰 Budget: " + budget + "€");
        labelBudget.setFont(new Font("Arial", Font.BOLD, 14));
        
        JLabel labelStrategie = new JLabel("🎯 Stratégie: " + strategie);
        labelStrategie.setFont(new Font("Arial", Font.BOLD, 14));
        
        // Couleur selon la stratégie
        Color couleurStrategie = Color.BLACK;
        String description = "";
        switch (strategie.toLowerCase()) {
            case "agressif": 
                couleurStrategie = Color.RED;
                description = "Augmente fortement à chaque tour";
                break;
            case "prudent": 
                couleurStrategie = Color.GREEN;
                description = "Augmentation progressive";
                break;
            case "opportuniste": 
                couleurStrategie = Color.ORANGE;
                description = "Attend le dernier tour";
                break;
            case "aleatoire":
                couleurStrategie = Color.MAGENTA;
                description = "Comportement imprévisible";
                break;
            default:
                couleurStrategie = Color.BLUE;
                description = "Stratégie équilibrée";
        }
        labelStrategie.setForeground(couleurStrategie);
        
        JLabel labelDescription = new JLabel("📝 " + description);
        labelDescription.setFont(new Font("Arial", Font.ITALIC, 11));
        
        infoPanel.add(labelNom);
        infoPanel.add(labelBudget);
        infoPanel.add(labelStrategie);
        infoPanel.add(labelDescription);
        
        // Zone de log
        logArea = new JTextArea(15, 50);
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        JScrollPane scrollPane = new JScrollPane(logArea);
        
        add(infoPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
    }
    
    public void afficherMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append("[" + new java.util.Date().toString().split(" ")[3] + "] " + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
    
    public void display() {
        setVisible(true);
    }
}