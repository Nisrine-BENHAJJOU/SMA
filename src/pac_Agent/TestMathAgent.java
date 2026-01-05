package pac_Agent;

import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentContainer;
import jade.wrapper.AgentController;

public class TestMathAgent {
    public static void main(String[] args) {
        try {
            Runtime rt = Runtime.instance();
            Profile p = new ProfileImpl();
            p.setParameter(Profile.MAIN_HOST, "localhost");
            p.setParameter(Profile.MAIN_PORT, "1099");
            p.setParameter(Profile.GUI, "true");
            
            AgentContainer mainContainer = rt.createMainContainer(p);
            
            // Tester différentes opérations
            String[][] tests = {
                {"addition", "10", "20"},
                {"soustraction", "50", "30"},
                {"multiplication", "5", "6"},
                {"division", "100", "4"}
            };
            
            for (int i = 0; i < tests.length; i++) {
                AgentController mathAgent = mainContainer.createNewAgent(
                    "MathAgent" + (i+1),
                    "pac_Agent.MathAgent",
                    new Object[]{tests[i][0], 
                                Double.parseDouble(tests[i][1]), 
                                Double.parseDouble(tests[i][2])}
                );
                mathAgent.start();
                Thread.sleep(2000); // Pause entre chaque agent
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}