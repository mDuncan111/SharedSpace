package coms309.sharedspace.service;

import coms309.sharedspace.model.Recipe;
import coms309.sharedspace.model.Grocery;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.RecipeRepository;
import coms309.sharedspace.repository.GroceryRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RecipeService {

    @Autowired
    private RecipeRepository recipeRepository;

    @Autowired
    private GroceryRepository groceryRepository;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    private final String GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<Recipe> generateRecipesFromGroceries(Apartment apartment, User user, String preferences) {
        try {
            // Get purchased groceries for the apartment
            List<Grocery> purchasedGroceries = groceryRepository.findByApartmentAndPurchased(apartment, true);

            if (purchasedGroceries.isEmpty()) {
                throw new RuntimeException("No purchased groceries found for this apartment");
            }

            // Create ingredient list
            String ingredients = purchasedGroceries.stream()
                .map(grocery -> grocery.getQuantity() + " " +
                      (grocery.getUnit() != null ? grocery.getUnit() : "units") + " " +
                      grocery.getItemName())
                .collect(Collectors.joining(", "));

            // Create prompt for Gemini
            String prompt = createRecipePrompt(ingredients, preferences);

            // Call Gemini API
            String geminiResponse = callGeminiAPI(prompt);

            // Parse response and create Recipe objects
            List<Recipe> recipes = parseGeminiResponse(geminiResponse, apartment, user);

            // Save recipes to database
            List<Recipe> savedRecipes = new ArrayList<>();
            for (Recipe recipe : recipes) {
                savedRecipes.add(recipeRepository.save(recipe));
            }

            return savedRecipes;

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate recipes: " + e.getMessage(), e);
        }
    }

    private String createRecipePrompt(String ingredients, String preferences) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("I have the following ingredients available: ").append(ingredients).append(". ");

        if (preferences != null && !preferences.trim().isEmpty()) {
            prompt.append("My preferences and requirements are: ").append(preferences).append(" ");
        }

        prompt.append("Please suggest 3 different recipes I can make using some or all of these ingredients. ");
        prompt.append("Make sure the recipes are practical, delicious, and consider any dietary restrictions or preferences mentioned. ");
        prompt.append("Format your response as valid JSON with the following exact structure:\n");
        prompt.append("{\n");
        prompt.append("  \"recipes\": [\n");
        prompt.append("    {\n");
        prompt.append("      \"title\": \"Recipe Name\",\n");
        prompt.append("      \"description\": \"Brief description of the dish\",\n");
        prompt.append("      \"ingredients\": [\"ingredient with quantity\", \"another ingredient with quantity\"],\n");
        prompt.append("      \"instructions\": [\"Step 1 detailed instruction\", \"Step 2 detailed instruction\"],\n");
        prompt.append("      \"prepTimeMinutes\": 15,\n");
        prompt.append("      \"cookTimeMinutes\": 30,\n");
        prompt.append("      \"servings\": 4,\n");
        prompt.append("      \"difficulty\": \"Easy\"\n");
        prompt.append("    }\n");
        prompt.append("  ]\n");
        prompt.append("}\n");
        prompt.append("IMPORTANT: Return ONLY valid JSON, no markdown formatting, no additional text before or after.");

        return prompt.toString();
    }

    private String callGeminiAPI(String prompt) {
        try {
            // Create headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // Create request body
            Map<String, Object> requestBody = new HashMap<>();

            Map<String, Object> contents = new HashMap<>();
            Map<String, Object> parts = new HashMap<>();
            parts.put("text", prompt);
            contents.put("parts", Arrays.asList(parts));
            requestBody.put("contents", Arrays.asList(contents));

            // Create request entity
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);

            // Make API call
            String url = GEMINI_API_URL + "?key=" + geminiApiKey;
            ResponseEntity<String> response = restTemplate.postForEntity(url, requestEntity, String.class);

            if (response.getStatusCode() == HttpStatus.OK) {
                return extractTextFromGeminiResponse(response.getBody());
            } else {
                throw new RuntimeException("Gemini API call failed with status: " + response.getStatusCode());
            }

        } catch (Exception e) {
            throw new RuntimeException("Error calling Gemini API: " + e.getMessage(), e);
        }
    }

    private String extractTextFromGeminiResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode candidates = root.get("candidates");
            if (candidates != null && candidates.isArray() && candidates.size() > 0) {
                JsonNode content = candidates.get(0).get("content");
                if (content != null) {
                    JsonNode parts = content.get("parts");
                    if (parts != null && parts.isArray() && parts.size() > 0) {
                        JsonNode text = parts.get(0).get("text");
                        if (text != null) {
                            return text.asText();
                        }
                    }
                }
            }
            throw new RuntimeException("Could not extract text from Gemini response");
        } catch (Exception e) {
            throw new RuntimeException("Error parsing Gemini response: " + e.getMessage(), e);
        }
    }

    private List<Recipe> parseGeminiResponse(String geminiResponse, Apartment apartment, User user) {
        try {
            // Clean up the response in case it has markdown formatting
            String cleanedResponse = geminiResponse.trim();
            if (cleanedResponse.startsWith("```json")) {
                cleanedResponse = cleanedResponse.substring(7);
            }
            if (cleanedResponse.endsWith("```")) {
                cleanedResponse = cleanedResponse.substring(0, cleanedResponse.length() - 3);
            }
            cleanedResponse = cleanedResponse.trim();

            JsonNode root = objectMapper.readTree(cleanedResponse);
            JsonNode recipesNode = root.get("recipes");

            List<Recipe> recipes = new ArrayList<>();

            if (recipesNode != null && recipesNode.isArray()) {
                for (JsonNode recipeNode : recipesNode) {
                    Recipe recipe = new Recipe();
                    recipe.setTitle(recipeNode.get("title").asText());
                    recipe.setDescription(recipeNode.get("description").asText());

                    // Parse ingredients
                    JsonNode ingredientsNode = recipeNode.get("ingredients");
                    List<String> ingredients = new ArrayList<>();
                    if (ingredientsNode != null && ingredientsNode.isArray()) {
                        for (JsonNode ingredient : ingredientsNode) {
                            ingredients.add(ingredient.asText());
                        }
                    }
                    recipe.setIngredients(ingredients);

                    // Parse instructions
                    JsonNode instructionsNode = recipeNode.get("instructions");
                    List<String> instructions = new ArrayList<>();
                    if (instructionsNode != null && instructionsNode.isArray()) {
                        for (JsonNode instruction : instructionsNode) {
                            instructions.add(instruction.asText());
                        }
                    }
                    recipe.setInstructions(instructions);

                    // Set other properties
                    if (recipeNode.has("prepTimeMinutes")) {
                        recipe.setPrepTimeMinutes(recipeNode.get("prepTimeMinutes").asInt());
                    }
                    if (recipeNode.has("cookTimeMinutes")) {
                        recipe.setCookTimeMinutes(recipeNode.get("cookTimeMinutes").asInt());
                    }
                    if (recipeNode.has("servings")) {
                        recipe.setServings(recipeNode.get("servings").asInt());
                    }
                    if (recipeNode.has("difficulty")) {
                        recipe.setDifficulty(recipeNode.get("difficulty").asText());
                    }

                    recipe.setApartment(apartment);
                    recipe.setGeneratedBy(user);

                    recipes.add(recipe);
                }
            }

            return recipes;

        } catch (Exception e) {
            throw new RuntimeException("Error parsing Gemini response: " + e.getMessage(), e);
        }
    }

    public List<Recipe> getRecipesByApartment(Apartment apartment) {
        return recipeRepository.findByApartmentOrderByCreatedDateDesc(apartment);
    }

    public List<Recipe> getFavoriteRecipes(Apartment apartment) {
        return recipeRepository.findByApartmentAndFavoriteOrderByCreatedDateDesc(apartment, true);
    }

    public Recipe toggleFavorite(Long recipeId) {
        Recipe recipe = recipeRepository.findById(recipeId)
            .orElseThrow(() -> new RuntimeException("Recipe not found"));
        recipe.setFavorite(!recipe.isFavorite());
        return recipeRepository.save(recipe);
    }

    public void deleteRecipe(Long recipeId) {
        if (!recipeRepository.existsById(recipeId)) {
            throw new RuntimeException("Recipe not found");
        }
        recipeRepository.deleteById(recipeId);
    }

    public Recipe getRecipeById(Long recipeId) {
        return recipeRepository.findById(recipeId)
            .orElseThrow(() -> new RuntimeException("Recipe not found"));
    }
}
