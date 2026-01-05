package tp4;

import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentContainer;
import jade.wrapper.AgentController;
import jade.wrapper.StaleProxyException;

public class EnchereMain {
    
    public static void main(String[] args) {
        // Démarrer la plateforme JADE
        Runtime rt = Runtime.instance();
        Profile p = new ProfileImpl();
        p.setParameter(Profile.MAIN_HOST, "localhost");
        p.setParameter(Profile.GUI, "true");
        
        AgentContainer mainContainer = rt.createMainContainer(p);
        
        try {
            System.out.println("=== DÉMARRAGE DU SYSTÈME D'ENCHÈRES MULTI-TOURS ===");
            
            // 1. Créer le VENDEUR (sans objet prédéfini)
            AgentController vendeur = mainContainer.createNewAgent(
                "Vendeur", 
                "tp4.AgentVendeur", 
                null);
            vendeur.start();
            System.out.println("✅ Vendeur créé");
            
            // 2. Créer le COMMISSAIRE-PRISEUR
            AgentController commissaire = mainContainer.createNewAgent(
                "Commissaire", 
                "tp4.AgentCommissaire", 
                null);
            commissaire.start();
            System.out.println("✅ Commissaire-priseur créé");
            
            // 3. Créer les ACHETEURS (4 acheteurs avec stratégies différentes)
            String[] nomsAcheteurs = {"Acheteur1", "Acheteur2", "Acheteur3", "Acheteur4"};
            double[] budgets = {1200.0, 1500.0, 1000.0, 1800.0};
            String[] strategies = {"agressif", "prudent", "opportuniste", "aleatoire"};
            
            for (int i = 0; i < 4; i++) {
                Object[] argsAcheteur = new Object[]{
                    nomsAcheteurs[i],
                    budgets[i],
                    strategies[i]
                };
                AgentController acheteur = mainContainer.createNewAgent(
                    nomsAcheteurs[i], 
                    "tp4.AgentAcheteur", 
                    argsAcheteur);
                acheteur.start();
                System.out.println("✅ " + nomsAcheteurs[i] + " créé (budget: " + budgets[i] + "€, stratégie: " + strategies[i] + ")");
            }
            
            System.out.println("\n=== SYSTÈME PRÊT ===");
            System.out.println("🎨 1 Vendeur: Spécifie l'objet artisanal");
            System.out.println("🏛️  1 Commissaire-priseur: Organise l'enchère multi-tours");
            System.out.println("👥 4 Acheteurs: Participants à l'enchère avec stratégies différentes");
            
        } catch (StaleProxyException e) {
            e.printStackTrace();
        }
    }
}