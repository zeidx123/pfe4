package com.example.back_end.service;

import org.springframework.stereotype.Service;

@Service
public class OrchestratorAgent {

    private final AssurGoAssistant validatorAgent;
    private final EstimatorAgent estimatorAgent;
    private final dev.langchain4j.model.chat.ChatLanguageModel orchestratorModel;

    public OrchestratorAgent(AssurGoAssistant validatorAgent, EstimatorAgent estimatorAgent, dev.langchain4j.model.chat.ChatLanguageModel orchestratorModel) {
        this.validatorAgent = validatorAgent;
        this.estimatorAgent = estimatorAgent;
        this.orchestratorModel = orchestratorModel;
    }

    /**
     * Traite de bout-en-bout le sinistre rapporté par l'utilisateur avec une éventuelle image.
     */
    public String processClaim(String userMessage, org.springframework.web.multipart.MultipartFile imageFile) {
        StringBuilder responseBuilder = new StringBuilder();

        // 1. Appel du Validator Agent (RAG)
        responseBuilder.append("🟢 **Analyse du contrat (Validator Agent) :**\n");
        String validatorResponse = validatorAgent.chat(userMessage);
        responseBuilder.append(validatorResponse).append("\n\n");

        String estimatorResponse = "Aucun dommage visuel fourni.";

        // 2. Si une image est fournie, Appel de l'Estimator Agent (Vision)
        if (imageFile != null && !imageFile.isEmpty()) {
            responseBuilder.append("📷 **Analyse des dommages (Estimator Agent) :**\n");
            estimatorResponse = estimatorAgent.analyzeDamage(imageFile, userMessage);
            responseBuilder.append(estimatorResponse).append("\n\n");
        } else {
            responseBuilder.append("ℹ️ ").append(estimatorResponse).append("\n\n");
        }

        // 3. Déduction finale de l'Orchestrateur (Avec l'IA Mistral)
        responseBuilder.append("⚖️ **Décision Finale de l'Orchestrateur :**\n");
            
        String orchestratorPrompt = """
            Tu es l'Agent Orchestrateur d'une compagnie d'assurance.
            Voici l'analyse du contrat (Validator) : "%s"
            Voici l'évaluation des dommages via photo (Estimator) : "%s"
            
            Fais une synthèse claire et définitive pour le client.
            Ensuite, attribue un "Score de Confiance de Couverture" sur 100%%. 
            Si le contrat évoque une exclusion ferme, le score doit être très bas (ex: 0%% ou 10%%) et le sinistre rejeté. 
            Si le validateur confirme la prise en charge, sois rassurant et attribue un score élevé.
            Sois professionnel et direct en 4 lignes maximum.
            """.formatted(validatorResponse, estimatorResponse);
            
        String decision = orchestratorModel.generate(orchestratorPrompt);
        responseBuilder.append(decision);

        return responseBuilder.toString();
    }
}
