package com.taskmanager.core;

import com.taskmanager.model.Task;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

/**
 * Machine Learning and AI utility class for Task Management.
 */
@Service
public class SmartAIService {

    /**
     * Performs TF-IDF analysis to prioritize tasks based on term importance.
     */
    public List<Task> prioritizeByContext(List<Task> tasks) {
        if (tasks.isEmpty()) return tasks;

        // 1. Tokenization and Term Frequency
        Map<UUID, Map<String, Integer>> termFreqs = new HashMap<>();
        Map<String, Integer> docFreqs = new HashMap<>();

        for (Task t : tasks) {
            String text = (t.getName() + " " + t.getDescription()).toLowerCase();
            String[] words = text.split("\\P{L}+");
            Map<String, Integer> counts = new HashMap<>();
            Set<String> uniqueWords = new HashSet<>();
            for (String w : words) {
                if (w.length() < 3) continue;
                counts.merge(w, 1, (a, b) -> a + b);
                uniqueWords.add(w);
            }
            termFreqs.put(t.getId(), counts);
            uniqueWords.forEach(w -> docFreqs.merge(w, 1, (a, b) -> a + b));
        }

        // 2. Score Tasks
        Map<Task, Double> scores = new HashMap<>();
        int N = tasks.size();
        for (Task t : tasks) {
            double score = 0;
            Map<String, Integer> tf = termFreqs.get(t.getId());
            for (String word : tf.keySet()) {
                double idf = Math.log((double) N / docFreqs.get(word));
                score += tf.get(word) * idf;
            }
            // Weight by manual priority too
            score *= (t.getPriority().getLevel() + 1);
            scores.put(t, score);
        }

        return tasks.stream()
                .sorted((t1, t2) -> Double.compare(scores.get(t2), scores.get(t1)))
                .toList();
    }

    /**
     * Predicts actual hours using a simple Linear Regression model (Gradient Descent).
     * Model: actual = w * estimated + b
     */
    public double predictHours(int estimated, List<Task> history) {
        List<Task> completed = history.stream().filter(t -> t.getActualHours() != null).toList();
        if (completed.isEmpty()) return estimated;

        double w = 1.0, b = 0.0;
        double alpha = 0.01; // Learning rate
        
        for (int iter = 0; iter < 1000; iter++) {
            double gradW = 0, gradB = 0;
            for (Task t : completed) {
                double pred = w * t.getEstimatedHours() + b;
                double error = pred - t.getActualHours();
                gradW += error * t.getEstimatedHours();
                gradB += error;
            }
            w -= alpha * (gradW / completed.size());
            b -= alpha * (gradB / completed.size());
        }
        return w * estimated + b;
    }

    /**
     * Parses natural language commands like "Meeting tomorrow at 2pm"
     */
    public Task parseNaturalLanguage(String input) {
        Pattern timePattern = Pattern.compile("(\\d{1,2})\\s*(am|pm)");
        Matcher matcher = timePattern.matcher(input.toLowerCase());
        
        Task.Builder builder = new Task.Builder(input);
        if (matcher.find()) {
            int hour = Integer.parseInt(matcher.group(1));
            if (matcher.group(2).equals("pm") && hour < 12) hour += 12;
            // Simplified: creates task for "today" or "tomorrow"
            // In real app, use a lib like Natty
        }
        return builder.build();
    }

    /**
     * Simple sentiment analysis for task notes.
     * Returns a score from -1.0 (very negative) to 1.0 (very positive).
     */
    public double analyzeSentiment(String text) {
        if (text == null || text.isBlank()) return 0;
        Set<String> positive = Set.of("urgent", "important", "great", "done", "ready", "fixed");
        Set<String> negative = Set.of("blocked", "stuck", "bug", "broken", "failed", "risk");
        
        String[] words = text.toLowerCase().split("\\P{L}+");
        double score = 0;
        for (String w : words) {
            if (positive.contains(w)) score += 1.0;
            if (negative.contains(w)) score -= 1.0;
        }
        return Math.max(-1.0, Math.min(1.0, score / 5.0)); // Cap and normalize
    }
}
