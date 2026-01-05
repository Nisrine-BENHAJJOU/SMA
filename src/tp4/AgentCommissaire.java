package tp4;

import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.*;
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

public class AgentCommissaire extends GuiAgent {
    private CommissaireGUI gui;
    private String objetEnchere;
    private double prixMinimum;
    private int toursMax;
    private int tourCourant;
    private Map<AID, Double> offresAcheteurs = new HashMap<AID, Double>();
    private Map<AID, java.util.List<Double>> historiqueOffres = new HashMap<AID, java.util.List<Double>>();
    private AID meilleurAcheteur;
    private double meilleureOffre = 0.0;
    private AID vendeur;
    private java.util.List<AID> acheteursActifs = new ArrayList<AID>();
    
    @Override
    protected void setup() {
        // Créer l'interface graphique
        gui = new CommissaireGUI(this);
        gui.display();
        
        // Enregistrement dans le DF
        enregistrerDansDF();
        
        System.out.println("🏛️  Agent Commissaire-priseur " + getAID().getName() + " prêt.");
        
        // Comportement pour recevoir les demandes des vendeurs
        addBehaviour(new CyclicBehaviour() {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.REQUEST);
                ACLMessage msg = receive(mt);
                if (msg != null) {
                    traiterDemandeVente(msg);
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
        sd.setType("commissaire-priseur");
        sd.setName(getLocalName());
        dfd.addServices(sd);
        
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
    }
    
    private void traiterDemandeVente(ACLMessage msg) {
        String content = msg.getContent();
        String[] parts = content.split("\\|");
        
        if (parts.length >= 3) {
            objetEnchere = parts[0];
            prixMinimum = Double.parseDouble(parts[1]);
            toursMax = Integer.parseInt(parts[2]);
            vendeur = msg.getSender();
            
            gui.afficherMessage("📩 NOUVELLE DEMANDE D'ENCHÈRE");
            gui.afficherMessage("   Vendeur: " + vendeur.getLocalName());
            gui.afficherMessage("   Objet: " + objetEnchere);
            gui.afficherMessage("   Prix minimum: " + prixMinimum + "€");
            gui.afficherMessage("   Nombre de tours: " + toursMax);
            
            // Initialiser l'enchère
            initialiserEnchere();
        }
    }
    
    private void initialiserEnchere() {
        gui.afficherMessage("\n=================================");
        gui.afficherMessage("🚀 LANCEMENT DE L'ENCHÈRE MULTI-TOURS");
        gui.afficherMessage("=================================");
        
        tourCourant = 1;
        offresAcheteurs.clear();
        historiqueOffres.clear();
        meilleureOffre = 0.0;
        meilleurAcheteur = null;
        acheteursActifs.clear();
        
        // Rechercher les acheteurs
        rechercherAcheteurs();
    }
    
    private void rechercherAcheteurs() {
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType("acheteur");
        template.addServices(sd);
        
        try {
            DFAgentDescription[] result = DFService.search(this, template);
            if (result.length > 0) {
                acheteursActifs.clear();
                for (DFAgentDescription dfd : result) {
                    acheteursActifs.add(dfd.getName());
                    historiqueOffres.put(dfd.getName(), new ArrayList<Double>());
                }
                gui.afficherMessage("👥 " + acheteursActifs.size() + " acheteur(s) trouvé(s)");
                lancerTour();
            } else {
                gui.afficherMessage("❌ Aucun acheteur disponible");
                informerVendeurEchec();
            }
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
    }
    
    private void lancerTour() {
        gui.afficherMessage("\n🔄 TOUR " + tourCourant + "/" + toursMax);
        gui.afficherMessage("-------------------------------");
        
        if (tourCourant > 1) {
            // Annoncer la meilleure offre du tour précédent
            annoncerMeilleureOffrePrecedente();
        }
        
        // Envoyer CFP pour ce tour
        envoyerCFPTour();
    }
    
    private void annoncerMeilleureOffrePrecedente() {
        if (meilleureOffre > 0) {
            gui.afficherMessage("📢 Meilleure offre actuelle: " + meilleureOffre + "€");
            
            // Informer les acheteurs de la meilleure offre (sans révéler l'acheteur)
            for (AID acheteur : acheteursActifs) {
                ACLMessage annonce = new ACLMessage(ACLMessage.INFORM);
                annonce.addReceiver(acheteur);
                annonce.setContent("ANNOUNCE|TOUR_" + (tourCourant-1) + "|" + meilleureOffre);
                annonce.setConversationId("annonce-enchere");
                send(annonce);
            }
        }
    }
    
    private void envoyerCFPTour() {
        offresAcheteurs.clear();
        
        // Envoyer CFP à tous les acheteurs actifs
        for (AID acheteur : acheteursActifs) {
            ACLMessage cfp = new ACLMessage(ACLMessage.CFP);
            cfp.addReceiver(acheteur);
            cfp.setContent(objetEnchere + "|" + prixMinimum + "|" + tourCourant + "|" + toursMax + "|" + meilleureOffre);
            cfp.setConversationId("enchere-tour-" + tourCourant);
            cfp.setReplyByDate(new Date(System.currentTimeMillis() + 8000)); // 8 secondes par tour
            send(cfp);
        }
        
        gui.afficherMessage("📤 CFP envoyés pour le tour " + tourCourant);
        gui.afficherMessage("⏳ Attente des offres... (8 secondes)");
        
        // Ajouter un comportement pour collecter les réponses de ce tour
        addBehaviour(new CollecteOffresTourBehaviour());
    }
    
    private class CollecteOffresTourBehaviour extends Behaviour {
        private int reponsesRecues = 0;
        private MessageTemplate mt;
        private long startTime;
        private final long TIMEOUT = 10000; // 10 secondes
        
        public CollecteOffresTourBehaviour() {
            this.mt = MessageTemplate.MatchConversationId("enchere-tour-" + tourCourant);
            this.startTime = System.currentTimeMillis();
        }
        
        @Override
        public void action() {
            ACLMessage msg = myAgent.receive(mt);
            if (msg != null) {
                reponsesRecues++;
                
                if (msg.getPerformative() == ACLMessage.PROPOSE) {
                    try {
                        double prix = Double.parseDouble(msg.getContent());
                        offresAcheteurs.put(msg.getSender(), prix);
                        
                        // Ajouter à l'historique
                        historiqueOffres.get(msg.getSender()).add(prix);
                        
                        gui.afficherMessage("💰 " + msg.getSender().getLocalName() + " propose: " + prix + "€");
                        
                        // Mettre à jour la meilleure offre
                        if (prix > meilleureOffre && prix >= prixMinimum) {
                            meilleureOffre = prix;
                            meilleurAcheteur = msg.getSender();
                        }
                    } catch (NumberFormatException e) {
                        gui.afficherMessage("⚠️ Offre invalide de " + msg.getSender().getLocalName());
                    }
                } else if (msg.getPerformative() == ACLMessage.REFUSE) {
                    gui.afficherMessage("❌ " + msg.getSender().getLocalName() + " abandonne");
                    acheteursActifs.remove(msg.getSender());
                }
                
                if (reponsesRecues >= acheteursActifs.size()) {
                    traiterResultatsTour();
                }
            } else if (System.currentTimeMillis() - startTime > TIMEOUT) {
                gui.afficherMessage("⏰ Timeout tour " + tourCourant);
                traiterResultatsTour();
            } else {
                block(500);
            }
        }
        
        @Override
        public boolean done() {
            return reponsesRecues >= acheteursActifs.size() || 
                   (System.currentTimeMillis() - startTime > TIMEOUT);
        }
    }
    
    private void traiterResultatsTour() {
        gui.afficherMessage("📊 Résultats tour " + tourCourant + ":");
        
        if (offresAcheteurs.isEmpty()) {
            gui.afficherMessage("   Aucune offre valide");
        } else {
            for (Map.Entry<AID, Double> entry : offresAcheteurs.entrySet()) {
                gui.afficherMessage("   • " + entry.getKey().getLocalName() + ": " + entry.getValue() + "€");
            }
        }
        
        if (meilleureOffre > 0) {
            gui.afficherMessage("   ✅ Meilleure offre: " + meilleureOffre + "€ (" + 
                               (meilleurAcheteur != null ? meilleurAcheteur.getLocalName() : "N/A") + ")");
        }
        
        // Vérifier si on passe au tour suivant ou si on termine
        if (tourCourant < toursMax && acheteursActifs.size() > 1) {
            tourCourant++;
            // Attendre 2 secondes avant le prochain tour
            addBehaviour(new OneShotBehaviour() {
                @Override
                public void action() {
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                    lancerTour();
                }
            });
        } else {
            // Terminer l'enchère
            terminerEnchere();
        }
    }
    
    private void terminerEnchere() {
        gui.afficherMessage("\n=================================");
        gui.afficherMessage("🎉 FIN DE L'ENCHÈRE");
        gui.afficherMessage("=================================");
        
        if (meilleurAcheteur != null && meilleureOffre >= prixMinimum) {
            gui.afficherMessage("🏆 GAGNANT: " + meilleurAcheteur.getLocalName());
            gui.afficherMessage("💰 PRIX FINAL: " + meilleureOffre + "€");
            
            // Afficher l'historique complet
            gui.afficherMessage("\n📈 HISTORIQUE DES OFFRES:");
            for (Map.Entry<AID, java.util.List<Double>> entry : historiqueOffres.entrySet()) {
                if (!entry.getValue().isEmpty()) {
                    gui.afficherMessage("   " + entry.getKey().getLocalName() + ": " + entry.getValue());
                }
            }
            
            // Accepter l'offre du gagnant
            accepterOffreGagnante();
            
            // Informer le vendeur
            informerVendeurSucces();
        } else {
            gui.afficherMessage("❌ ENCHÈRE SANS GAGNANT");
            gui.afficherMessage("   Aucune offre valide n'a été reçue");
            informerVendeurEchec();
        }
    }
    
    private void accepterOffreGagnante() {
        ACLMessage acceptMsg = new ACLMessage(ACLMessage.ACCEPT_PROPOSAL);
        acceptMsg.addReceiver(meilleurAcheteur);
        acceptMsg.setContent(objetEnchere + "|" + meilleureOffre + "|TOUR_FINAL");
        acceptMsg.setConversationId("resultat-enchere");
        send(acceptMsg);
        
        gui.afficherMessage("✅ Offre acceptée envoyée à " + meilleurAcheteur.getLocalName());
    }
    
    private void informerVendeurSucces() {
        ACLMessage infoMsg = new ACLMessage(ACLMessage.INFORM);
        infoMsg.addReceiver(vendeur);
        infoMsg.setContent("✅ ENCHÈRE REMPORTÉE EN " + tourCourant + " TOURS! " + 
                          objetEnchere + " vendu à " + meilleurAcheteur.getLocalName() + 
                          " pour " + meilleureOffre + "€");
        send(infoMsg);
        
        gui.afficherMessage("📤 Résultat envoyé au vendeur");
    }
    
    private void informerVendeurEchec() {
        if (vendeur != null) {
            ACLMessage infoMsg = new ACLMessage(ACLMessage.INFORM);
            infoMsg.addReceiver(vendeur);
            infoMsg.setContent("❌ ENCHÈRE ÉCHOUÉE! Aucune offre valide pour " + objetEnchere);
            send(infoMsg);
        }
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
        System.out.println("👋 Agent Commissaire " + getAID().getName() + " terminé.");
    }
}

class CommissaireGUI extends JFrame {
    private AgentCommissaire agent;
    private JTextArea logArea;
    
    public CommissaireGUI(AgentCommissaire a) {
        super("🏛️  Commissaire-priseur - " + a.getLocalName());
        this.agent = a;
        
        initComponents();
    }
    
    private void initComponents() {
        setLayout(new BorderLayout());
        setSize(800, 550);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        
        // Titre
        JLabel titleLabel = new JLabel("🏛️  COMMISSAIRE-PRISEUR - Enchères Multi-Tours", JLabel.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        titleLabel.setForeground(new Color(70, 70, 200));
        add(titleLabel, BorderLayout.NORTH);
        
        // Zone de log
        logArea = new JTextArea(22, 70);
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logArea.setBackground(new Color(245, 245, 245));
        JScrollPane scrollPane = new JScrollPane(logArea);
        
        add(scrollPane, BorderLayout.CENTER);
        
        // Panel d'information
        JPanel infoPanel = new JPanel(new GridLayout(2, 3, 10, 5));
        infoPanel.setBorder(BorderFactory.createTitledBorder("ℹ️  Système d'enchères multi-tours"));
        
        infoPanel.add(createInfoLabel("🎯 Règle", "Plus haute offre gagne"));
        infoPanel.add(createInfoLabel("🔄 Tours", "Multi-tours adaptatifs"));
        infoPanel.add(createInfoLabel("⏱️  Temps/tour", "8 secondes"));
        infoPanel.add(createInfoLabel("📢 Annonces", "Meilleure offre cachée"));
        infoPanel.add(createInfoLabel("📊 Stratégies", "Acheteurs adaptatifs"));
        infoPanel.add(createInfoLabel("🏆 Attribution", "Au mieux-disant"));
        
        add(infoPanel, BorderLayout.SOUTH);
    }
    
    private JLabel createInfoLabel(String titre, String valeur) {
        JLabel label = new JLabel("<html><b>" + titre + ":</b><br>" + valeur + "</html>");
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }
    
    public void afficherMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
    
    public void display() {
        setVisible(true);
    }
}