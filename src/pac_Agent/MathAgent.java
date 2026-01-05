package pac_Agent;

import jade.core.Agent;

public class MathAgent extends Agent {
    
    protected void setup() {
        System.out.println("\n=== MathAgent ===");
        
        Object[] args = getArguments();
        if (args != null && args.length == 3) {
            String operation = (String) args[0];
            double num1 = Double.parseDouble(args[1].toString());
            double num2 = Double.parseDouble(args[2].toString());
            
            System.out.println("Agent MathAgent a reçu les paramètres :");
            System.out.println("- Opération : " + operation);
            System.out.println("- Nombre 1 : " + num1);
            System.out.println("- Nombre 2 : " + num2);
            
            double resultat = 0;
            switch (operation.toLowerCase()) {
                case "addition":
                    resultat = num1 + num2;
                    break;
                case "soustraction":
                    resultat = num1 - num2;
                    break;
                case "multiplication":
                    resultat = num1 * num2;
                    break;
                case "division":
                    if (num2 != 0) {
                        resultat = num1 / num2;
                    } else {
                        System.out.println("Erreur: Division par zéro !");
                        return;
                    }
                    break;
                default:
                    System.out.println("Opération non reconnue: " + operation);
                    return;
            }
            
            System.out.println("Résultat de l'opération " + operation + " : " + resultat);
            
        } else {
            System.out.println("Paramètres incorrects. Format: [opération, nombre1, nombre2]");
        }
        
        doDelete(); // Terminer après l'exécution
    }
}