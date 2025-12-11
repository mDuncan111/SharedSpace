package coms309.sharedspace.dto;

public class RecipeGenerationRequest {
    private String preferences;
    private String dietaryRestrictions;
    private String mealType; // breakfast, lunch, dinner, snack
    private Integer maxPrepTime;
    private String difficulty; // Easy, Medium, Hard

    public RecipeGenerationRequest() {}

    public RecipeGenerationRequest(String preferences) {
        this.preferences = preferences;
    }

    // Getters and Setters
    public String getPreferences() {
        return preferences;
    }

    public void setPreferences(String preferences) {
        this.preferences = preferences;
    }

    public String getDietaryRestrictions() {
        return dietaryRestrictions;
    }

    public void setDietaryRestrictions(String dietaryRestrictions) {
        this.dietaryRestrictions = dietaryRestrictions;
    }

    public String getMealType() {
        return mealType;
    }

    public void setMealType(String mealType) {
        this.mealType = mealType;
    }

    public Integer getMaxPrepTime() {
        return maxPrepTime;
    }

    public void setMaxPrepTime(Integer maxPrepTime) {
        this.maxPrepTime = maxPrepTime;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    @Override
    public String toString() {
        return "RecipeGenerationRequest{" +
                "preferences='" + preferences + '\'' +
                ", dietaryRestrictions='" + dietaryRestrictions + '\'' +
                ", mealType='" + mealType + '\'' +
                ", maxPrepTime=" + maxPrepTime +
                ", difficulty='" + difficulty + '\'' +
                '}';
    }
}
