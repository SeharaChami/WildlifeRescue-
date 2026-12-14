package service;

import enums.AnimalCondition;
import enums.PriorityLevel;
import model.Incident;

public class PriorityCalculator {
    public int priorityScore(Incident incident) {
        int score = Math.min(incident.getAnimalCount(), 3);

        if (incident.isImmediateDanger()) {
            score += 4;
        }

        AnimalCondition condition = incident.getAnimal().getCondition();
        if (condition == AnimalCondition.INJURED || condition == AnimalCondition.TRAPPED) {
            score += 3;
        } else if (condition == AnimalCondition.ABANDONED) {
            score += 2;
        } else {
            score += 1;
        }
        return score;
    }

    public PriorityLevel categorise(int score) {
        if (score >= 9) {
            return PriorityLevel.CRITICAL;
        } else if (score >= 7) {
            return PriorityLevel.HIGH;
        } else if (score >= 4) {
            return PriorityLevel.MEDIUM;
        }
        return PriorityLevel.LOW;
    }
}
