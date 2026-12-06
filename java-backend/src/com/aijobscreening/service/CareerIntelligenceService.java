package com.aijobscreening.service;

import com.aijobscreening.ai.GeminiClient;
import com.aijobscreening.ai.GeminiConfig;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Service managing Career Intelligence Report generation, interview question synthesis,
 * and dynamic upskilling simulation.
 */
public class CareerIntelligenceService {

    private final GeminiClient geminiClient;

    public CareerIntelligenceService() {
        this.geminiClient = new GeminiClient();
    }

    public CareerIntelligenceService(GeminiClient geminiClient) {
        this.geminiClient = geminiClient;
    }

    /**
     * Generates a complete Career Intelligence assessment.
     * Tries Gemini API; gracefully falls back to high-fidelity Heuristic Engine.
     */
    public String generateCareerReport(String resumeText, String jobTitle, String jobDesc,
                                       String requiredSkillsStr, List<String> companiesList) {

        if (companiesList == null || companiesList.isEmpty()) {
            companiesList = Arrays.asList("Google", "Amazon", "Microsoft", "Zoho", "Freshworks", "Intuit", "Meta", "Apple", "PhonePe", "Uber");
        }

        // 1. Try Gemini AI if configured
        if (GeminiConfig.isConfigured()) {
            try {
                String prompt = "You are an advanced Career Intelligence AI. Analyze the candidate's resume against the target job.\n"
                        + "JOB DETAILS:\n- Title: " + (jobTitle != null ? jobTitle : "Software Engineer") + "\n"
                        + "- Description: " + (jobDesc != null ? jobDesc : "Not specified") + "\n"
                        + "- Required Skills: " + (requiredSkillsStr != null ? requiredSkillsStr : "Not specified") + "\n\n"
                        + "CANDIDATE RESUME:\n" + resumeText + "\n\n"
                        + "COMPANIES FOR COMPATIBILITY (50 to 98 score):\n" + String.join(", ", companiesList) + "\n\n"
                        + "Provide complete analysis strictly in valid JSON matching schema:\n"
                        + "{\n"
                        + "  \"resume_match_score\": {\"overall\": 85, \"technical_skills\": 90, \"projects\": 80, \"education\": 75, \"experience\": 85},\n"
                        + "  \"skill_gap\": {\"matched_skills\": [\"Java\"], \"missing_skills\": [\"Docker\"], \"recommended_skills\": [\"AWS\"]},\n"
                        + "  \"company_compatibility\": [{\"company_name\": \"Google\", \"compatibility_score\": 75}],\n"
                        + "  \"interview_readiness\": {\"programming\": 80, \"project\": 80, \"communication\": 85, \"problem_solving\": 75, \"overall\": 80},\n"
                        + "  \"learning_roadmap\": [{\"week\": \"Week 1\", \"topic\": \"Topic\", \"details\": \"Details\"}],\n"
                        + "  \"recruiter_explanation\": {\"suitability\": \"...\", \"strengths\": [\"...\"], \"weaknesses\": [\"...\"], \"improvement_areas\": [\"...\"], \"recommendation_reason\": \"...\"},\n"
                        + "  \"interview_questions\": {\"technical\": [\"...\"], \"programming\": [\"...\"], \"projects\": [\"...\"], \"hr\": [\"...\"], \"problem_solving\": [\"...\"]},\n"
                        + "  \"career_summary\": \"...\"\n"
                        + "}\n"
                        + "Return ONLY valid JSON. No markdown wrappers.";

                String raw = geminiClient.generateContent(prompt);
                String cleaned = cleanJsonWrapper(raw);
                if (cleaned.contains("\"resume_match_score\"") && cleaned.contains("\"skill_gap\"")) {
                    return cleaned;
                }
            } catch (Exception e) {
                System.err.println("[CareerIntelligenceService] Gemini API failed: " + e.getMessage() + ". Using Heuristic Engine.");
            }
        }

        // 2. Fallback to Heuristic Engine
        return heuristicCareerReport(resumeText, jobTitle, jobDesc, requiredSkillsStr, companiesList);
    }

    /**
     * High-fidelity Heuristic Career Report Generator matching Python implementation.
     */
    public String heuristicCareerReport(String resumeText, String jobTitle, String jobDesc,
                                        String requiredSkillsStr, List<String> companiesList) {

        String resumeLower = resumeText != null ? resumeText.toLowerCase() : "";

        // 1. Parse Required Skills
        List<String> reqSkills = new ArrayList<>();
        if (requiredSkillsStr != null && !requiredSkillsStr.trim().isEmpty()) {
            for (String s : requiredSkillsStr.replace(',', ';').split(";")) {
                if (!s.trim().isEmpty()) reqSkills.add(s.trim());
            }
        }
        if (reqSkills.isEmpty()) {
            reqSkills = Arrays.asList("Java", "Python", "SQL", "REST APIs", "Data Structures");
        }

        // 2. Matched & Missing
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String skill : reqSkills) {
            String skLower = skill.toLowerCase();
            if (Pattern.compile("\\b" + Pattern.quote(skLower) + "\\b").matcher(resumeLower).find() || resumeLower.contains(skLower)) {
                matched.add(skill);
            } else {
                missing.add(skill);
            }
        }
        if (matched.isEmpty()) {
            matched.add(reqSkills.get(0));
            missing.remove(reqSkills.get(0));
        }

        // 3. Recommended Skills
        List<String> recommended = Arrays.asList("Docker", "Kubernetes", "AWS Cloud", "System Design", "Microservices");
        List<String> finalRecommended = new ArrayList<>();
        for (String r : recommended) {
            if (!matched.contains(r) && finalRecommended.size() < 4) {
                finalRecommended.add(r);
            }
        }

        // 4. Scores
        double matchRatio = (double) matched.size() / reqSkills.size();
        int techScore = (int) Math.min(98, Math.max(55, Math.round(50 + matchRatio * 45)));

        String[] projKeywords = {"project", "developed", "built", "implemented", "portfolio", "github", "deployed"};
        int projHits = 0;
        for (String kw : projKeywords) if (resumeLower.contains(kw)) projHits++;
        int projScore = Math.min(96, 65 + projHits * 5);

        String[] eduKeywords = {"bachelor", "master", "degree", "b.s", "m.s", "university", "college", "education", "btech", "mtech"};
        boolean hasEdu = false;
        for (String kw : eduKeywords) if (resumeLower.contains(kw)) { hasEdu = true; break; }
        int eduScore = hasEdu ? 85 : 70;

        String[] expKeywords = {"experience", "internship", "work", "year", "professional", "job", "senior", "junior"};
        int expHits = 0;
        for (String kw : expKeywords) if (resumeLower.contains(kw)) expHits++;
        int expScore = Math.min(95, 60 + expHits * 6);

        int overall = (int) Math.min(98, Math.max(50, Math.round(0.4 * techScore + 0.2 * projScore + 0.1 * eduScore + 0.3 * expScore)));

        // 5. Company Compatibility
        Map<String, Integer> baseComp = new HashMap<>();
        baseComp.put("Google", Math.max(50, overall - 7));
        baseComp.put("Amazon", Math.max(50, overall - 4));
        baseComp.put("Microsoft", Math.max(50, overall - 3));
        baseComp.put("Zoho", Math.min(98, overall + 6));
        baseComp.put("Freshworks", Math.min(98, overall + 4));
        baseComp.put("Intuit", Math.min(98, overall + 2));
        baseComp.put("PhonePe", Math.min(98, overall + 1));
        baseComp.put("Uber", Math.max(50, overall - 5));
        baseComp.put("Meta", Math.max(50, overall - 6));
        baseComp.put("Apple", Math.max(50, overall - 8));

        StringBuilder compJson = new StringBuilder("[");
        for (int i = 0; i < companiesList.size(); i++) {
            String c = companiesList.get(i);
            int score = baseComp.getOrDefault(c, Math.min(98, Math.max(50, overall + (c.hashCode() % 10))));
            if (i > 0) compJson.append(",");
            compJson.append("{\"company_name\":\"").append(escape(c)).append("\",\"compatibility_score\":").append(score).append("}");
        }
        compJson.append("]");

        // 6. Interview Readiness
        int prog = Math.min(98, Math.max(50, techScore - 4));
        int comm = (resumeLower.contains("communication") || resumeLower.contains("team")) ? 82 : 75;
        int prob = Math.min(98, Math.max(50, techScore - 6));
        int readyOverall = (prog + projScore + comm + prob) / 4;

        // 7. Learning Roadmap
        List<String> roadmapTopics = new ArrayList<>(missing);
        roadmapTopics.addAll(finalRecommended);
        if (roadmapTopics.size() < 4) roadmapTopics.add("System Architecture");
        if (roadmapTopics.size() < 4) roadmapTopics.add("Mock Interviews");

        String w1 = roadmapTopics.size() > 0 ? roadmapTopics.get(0) : "Core Fundamentals";
        String w2 = roadmapTopics.size() > 1 ? roadmapTopics.get(1) : "Intermediate Architecture";
        String w3 = roadmapTopics.size() > 2 ? roadmapTopics.get(2) : "Cloud Deployment";
        String w4 = roadmapTopics.size() > 3 ? roadmapTopics.get(3) : "Mock Interviews & DSA";

        String roadmapJson = "["
                + "{\"week\":\"Week 1\",\"topic\":\"Learn " + escape(w1) + " Fundamentals\",\"details\":\"Understand basic principles, core syntaxes, and set up your local development workspace.\"},"
                + "{\"week\":\"Week 2\",\"topic\":\"Build Intermediate Projects with " + escape(w2) + "\",\"details\":\"Create micro-applications, practice layouts/endpoints, and handle real-world states.\"},"
                + "{\"week\":\"Week 3\",\"topic\":\"Integrate " + escape(w3) + " and Deploy\",\"details\":\"Incorporate database connectivity, REST APIs, or cloud deployment.\"},"
                + "{\"week\":\"Week 4\",\"topic\":\"Optimize Portfolio & " + escape(w4) + "\",\"details\":\"Solve DSA challenges, refine code on GitHub, and practice mock interviews.\"}"
                + "]";

        // 8. Recruiter Explanation
        String suitability = overall >= 80 ? "Candidate has a strong profile matching most required stack components."
                           : overall >= 70 ? "Candidate displays promising potential but has specific technical gaps to address."
                           : "Candidate profile has major skill gaps relative to the job criteria.";

        String strengths = "[\"Demonstrated knowledge in key requirements: " + escape(String.join(", ", matched)) + "\",\"Coherent project timeline and credentials mentioned in resume\",\"Strong foundation in core developer fundamentals\"]";
        String weaknesses = "[\"Missing required technical proficiencies: " + escape(missing.isEmpty() ? "None" : String.join(", ", missing)) + "\",\"Needs to demonstrate hands-on application of simulated skills\"]";
        String improvements = "[\"Address missing skill gaps in " + escape(missing.isEmpty() ? "advanced concepts" : String.join(", ", missing)) + "\",\"Enhance code deployment portfolio on GitHub\"]";
        String recommendation = "With an overall match score of " + overall + "%, the candidate possesses the critical capabilities to succeed, provided they upskill in " + escape(missing.isEmpty() ? "supplementary toolsets" : missing.get(0)) + ".";

        // Build Final JSON
        return "{"
                + "\"resume_match_score\":{\"overall\":" + overall + ",\"technical_skills\":" + techScore + ",\"projects\":" + projScore + ",\"education\":" + eduScore + ",\"experience\":" + expScore + "},"
                + "\"skill_gap\":{\"matched_skills\":" + listToJson(matched) + ",\"missing_skills\":" + listToJson(missing) + ",\"recommended_skills\":" + listToJson(finalRecommended) + "},"
                + "\"company_compatibility\":" + compJson + ","
                + "\"interview_readiness\":{\"programming\":" + prog + ",\"project\":" + projScore + ",\"communication\":" + comm + ",\"problem_solving\":" + prob + ",\"overall\":" + readyOverall + "},"
                + "\"learning_roadmap\":" + roadmapJson + ","
                + "\"recruiter_explanation\":{\"suitability\":\"" + escape(suitability) + "\",\"strengths\":" + strengths + ",\"weaknesses\":" + weaknesses + ",\"improvement_areas\":" + improvements + ",\"recommendation_reason\":\"" + escape(recommendation) + "\"},"
                + "\"interview_questions\":{"
                + "\"technical\":[\"Explain the lifecycle and best practices when utilizing " + escape(matched.get(0)) + ".\",\"How does " + escape(matched.get(0)) + " compare with alternative tools in the industry?\",\"What database optimization techniques have you applied in your applications?\"],"
                + "\"programming\":[\"Write an optimized function to find duplicates in an array.\",\"Implement binary search or two-pointer traversal in code.\"],"
                + "\"projects\":[\"Walk us through one of the key projects listed in your resume. What was your core contribution?\",\"Explain the technical challenges you faced in your projects and how you resolved them.\"],"
                + "\"hr\":[\"Why are you interested in this role for " + escape(jobTitle != null ? jobTitle : "Software Engineer") + "?\",\"Describe a situation where you had to learn a completely new framework on a tight deadline.\"],"
                + "\"problem_solving\":[\"How would you address a sudden surge of traffic causing slow API response times?\",\"If a feature you deployed breaks a production database, what are your immediate recovery steps?\"]"
                + "},"
                + "\"career_summary\":\"The candidate has demonstrated a matching score of " + overall + "% for the " + escape(jobTitle != null ? jobTitle : "Software Engineer") + " role. They possess valuable skills in " + escape(String.join(", ", matched)) + " which matches key criteria. Following the recommended 4-week roadmap will elevate their readiness significantly.\""
                + "}";
    }

    /**
     * Dynamic simulation recalculation matching Python recalculate_simulated_report.
     */
    public String recalculateSimulation(String originalReportJson, List<String> simulatedSkills, List<String> companiesList) {
        if (companiesList == null || companiesList.isEmpty()) {
            companiesList = Arrays.asList("Google", "Amazon", "Microsoft", "Zoho", "Freshworks", "Intuit", "Meta", "Apple", "PhonePe", "Uber");
        }

        // Simple JSON extractor for current scores
        int origTech = extractInt(originalReportJson, "technical_skills", 70);
        int origProjects = extractInt(originalReportJson, "projects", 70);
        int origOverall = extractInt(originalReportJson, "overall", 70);
        int eduScore = extractInt(originalReportJson, "education", 75);
        int expScore = extractInt(originalReportJson, "experience", 75);
        int comm = extractInt(originalReportJson, "communication", 80);

        List<String> origMatched = extractStringList(originalReportJson, "matched_skills");
        List<String> origMissing = extractStringList(originalReportJson, "missing_skills");
        List<String> origRecommended = extractStringList(originalReportJson, "recommended_skills");

        Set<String> newMatchedSet = new LinkedHashSet<>(origMatched);
        newMatchedSet.addAll(simulatedSkills);
        List<String> newMatched = new ArrayList<>(newMatchedSet);

        List<String> newMissing = new ArrayList<>();
        for (String m : origMissing) {
            if (!simulatedSkills.contains(m)) newMissing.add(m);
        }

        // Calculate acquired fraction
        Set<String> potential = new HashSet<>(origMissing);
        potential.addAll(origRecommended);

        double acquiredFraction = 1.0;
        if (!potential.isEmpty()) {
            int hits = 0;
            for (String s : simulatedSkills) {
                if (potential.contains(s)) hits++;
            }
            acquiredFraction = Math.min(1.0, (double) hits / potential.size());
        }

        int techScore = (int) Math.min(98, Math.max(origTech, Math.round(origTech + (98 - origTech) * acquiredFraction)));
        int projScore = (int) Math.min(98, Math.max(origProjects, Math.round(origProjects + (98 - origProjects) * acquiredFraction)));
        int overallScore = (int) Math.min(98, Math.max(origOverall, Math.round(0.4 * techScore + 0.2 * projScore + 0.1 * eduScore + 0.3 * expScore)));

        // Re-calculate Company Compatibility
        Map<String, Integer> baseComp = new HashMap<>();
        baseComp.put("Google", Math.max(50, overallScore - 7));
        baseComp.put("Amazon", Math.max(50, overallScore - 4));
        baseComp.put("Microsoft", Math.max(50, overallScore - 3));
        baseComp.put("Zoho", Math.min(98, overallScore + 6));
        baseComp.put("Freshworks", Math.min(98, overallScore + 4));
        baseComp.put("Intuit", Math.min(98, overallScore + 2));
        baseComp.put("PhonePe", Math.min(98, overallScore + 1));
        baseComp.put("Uber", Math.max(50, overallScore - 5));
        baseComp.put("Meta", Math.max(50, overallScore - 6));
        baseComp.put("Apple", Math.max(50, overallScore - 8));

        StringBuilder compJson = new StringBuilder("[");
        for (int i = 0; i < companiesList.size(); i++) {
            String c = companiesList.get(i);
            int score = baseComp.getOrDefault(c, Math.min(98, Math.max(50, overallScore + (c.hashCode() % 10))));
            if (i > 0) compJson.append(",");
            compJson.append("{\"company_name\":\"").append(escape(c)).append("\",\"compatibility_score\":").append(score).append("}");
        }
        compJson.append("]");

        int prog = Math.min(98, Math.max(50, techScore - 4));
        int prob = Math.min(98, Math.max(50, techScore - 6));
        int readyOverall = (prog + projScore + comm + prob) / 4;

        return "{"
                + "\"resume_match_score\":{\"overall\":" + overallScore + ",\"technical_skills\":" + techScore + ",\"projects\":" + projScore + ",\"education\":" + eduScore + ",\"experience\":" + expScore + "},"
                + "\"skill_gap\":{\"matched_skills\":" + listToJson(newMatched) + ",\"missing_skills\":" + listToJson(newMissing) + ",\"recommended_skills\":" + listToJson(origRecommended) + "},"
                + "\"company_compatibility\":" + compJson + ","
                + "\"interview_readiness\":{\"programming\":" + prog + ",\"project\":" + projScore + ",\"communication\":" + comm + ",\"problem_solving\":" + prob + ",\"overall\":" + readyOverall + "}"
                + "}";
    }

    private String cleanJsonWrapper(String s) {
        if (s == null) return "{}";
        String trimmed = s.trim();
        if (trimmed.startsWith("```json")) trimmed = trimmed.substring(7);
        if (trimmed.startsWith("```")) trimmed = trimmed.substring(3);
        if (trimmed.endsWith("```")) trimmed = trimmed.substring(0, trimmed.length() - 3);
        return trimmed.trim();
    }

    private int extractInt(String json, String key, int defVal) {
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(\\d+)");
        java.util.regex.Matcher m = p.matcher(json);
        if (m.find()) {
            try { return Integer.parseInt(m.group(1)); } catch (Exception ignored) {}
        }
        return defVal;
    }

    private List<String> extractStringList(String json, String key) {
        List<String> list = new ArrayList<>();
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL);
        java.util.regex.Matcher m = p.matcher(json);
        if (m.find()) {
            String arr = m.group(1);
            Pattern itemPattern = Pattern.compile("\"(.*?)\"");
            java.util.regex.Matcher im = itemPattern.matcher(arr);
            while (im.find()) {
                list.add(im.group(1));
            }
        }
        return list;
    }

    private String listToJson(List<String> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append("\"").append(escape(list.get(i))).append("\"");
        }
        sb.append("]");
        return sb.toString();
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
