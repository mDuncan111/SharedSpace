package coms309.sharedspace.controller;

import coms309.sharedspace.dto.RecipeDTO;
import coms309.sharedspace.dto.RecipeGenerationRequest;
import coms309.sharedspace.model.Recipe;
import coms309.sharedspace.model.User;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.repository.UserRepository;
import coms309.sharedspace.service.DtoMappingService;
import coms309.sharedspace.service.RecipeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recipes")
@CrossOrigin(origins = "*", maxAge = 3600)
public class RecipeController {

    @Autowired
    private RecipeService recipeService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DtoMappingService dtoMappingService;

    /**
     * Generate recipes based on purchased groceries
     * POST /api/recipes/generate
     */
    @PostMapping("/generate")
    public ResponseEntity<?> generateRecipes(
            @RequestParam String userEmail,
            @RequestBody RecipeGenerationRequest request) {
        try {
            // Find user by email
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Check if user has an apartment
            Apartment apartment = user.getApartment();
            if (apartment == null) {
                return ResponseEntity.badRequest()
                        .body("User must be part of an apartment to generate recipes");
            }

            // Build preferences string
            StringBuilder preferences = new StringBuilder();
            if (request.getPreferences() != null) {
                preferences.append(request.getPreferences()).append(". ");
            }
            if (request.getDietaryRestrictions() != null) {
                preferences.append("Dietary restrictions: ").append(request.getDietaryRestrictions()).append(". ");
            }
            if (request.getMealType() != null) {
                preferences.append("Meal type: ").append(request.getMealType()).append(". ");
            }
            if (request.getMaxPrepTime() != null) {
                preferences.append("Maximum prep time: ").append(request.getMaxPrepTime()).append(" minutes. ");
            }
            if (request.getDifficulty() != null) {
                preferences.append("Preferred difficulty: ").append(request.getDifficulty()).append(". ");
            }

            // Generate recipes
            List<Recipe> recipes = recipeService.generateRecipesFromGroceries(
                    apartment, user, preferences.toString().trim());

            List<RecipeDTO> recipeDTOs = dtoMappingService.convertToRecipeDTOList(recipes);
            return ResponseEntity.ok(recipeDTOs);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error generating recipes: " + e.getMessage());
        }
    }

    /**
     * Get all recipes for user's apartment
     * GET /api/recipes
     */
    @GetMapping
    public ResponseEntity<?> getRecipes(@RequestParam String userEmail) {
        try {
            // Find user by email
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Check if user has an apartment
            Apartment apartment = user.getApartment();
            if (apartment == null) {
                return ResponseEntity.badRequest()
                        .body("User must be part of an apartment to view recipes");
            }

            List<Recipe> recipes = recipeService.getRecipesByApartment(apartment);
            List<RecipeDTO> recipeDTOs = dtoMappingService.convertToRecipeDTOList(recipes);
            return ResponseEntity.ok(recipeDTOs);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error fetching recipes: " + e.getMessage());
        }
    }

    /**
     * Get favorite recipes for user's apartment
     * GET /api/recipes/favorites
     */
    @GetMapping("/favorites")
    public ResponseEntity<?> getFavoriteRecipes(@RequestParam String userEmail) {
        try {
            // Find user by email
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Check if user has an apartment
            Apartment apartment = user.getApartment();
            if (apartment == null) {
                return ResponseEntity.badRequest()
                        .body("User must be part of an apartment to view recipes");
            }

            List<Recipe> favoriteRecipes = recipeService.getFavoriteRecipes(apartment);
            List<RecipeDTO> recipeDTOs = dtoMappingService.convertToRecipeDTOList(favoriteRecipes);
            return ResponseEntity.ok(recipeDTOs);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error fetching favorite recipes: " + e.getMessage());
        }
    }

    /**
     * Get a specific recipe by ID
     * GET /api/recipes/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getRecipe(
            @RequestParam String userEmail,
            @PathVariable Long id) {
        try {
            // Find user by email
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Get recipe
            Recipe recipe = recipeService.getRecipeById(id);

            // Check if recipe belongs to user's apartment
            if (user.getApartment() == null || !recipe.getApartment().getId().equals(user.getApartment().getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("You don't have access to this recipe");
            }

            RecipeDTO recipeDTO = dtoMappingService.convertToRecipeDTO(recipe);
            return ResponseEntity.ok(recipeDTO);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error fetching recipe: " + e.getMessage());
        }
    }

    /**
     * Toggle favorite status of a recipe
     * PUT /api/recipes/{id}/favorite
     */
    @PutMapping("/{id}/favorite")
    public ResponseEntity<?> toggleFavorite(
            @RequestParam String userEmail,
            @PathVariable Long id) {
        try {
            // Find user by email
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Get recipe and verify access
            Recipe recipe = recipeService.getRecipeById(id);
            if (user.getApartment() == null || !recipe.getApartment().getId().equals(user.getApartment().getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("You don't have access to this recipe");
            }

            Recipe updatedRecipe = recipeService.toggleFavorite(id);
            RecipeDTO recipeDTO = dtoMappingService.convertToRecipeDTO(updatedRecipe);
            return ResponseEntity.ok(recipeDTO);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error toggling favorite status: " + e.getMessage());
        }
    }

    /**
     * Delete a recipe
     * DELETE /api/recipes/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteRecipe(
            @RequestParam String userEmail,
            @PathVariable Long id) {
        try {
            // Find user by email
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Get recipe and verify access
            Recipe recipe = recipeService.getRecipeById(id);
            if (user.getApartment() == null || !recipe.getApartment().getId().equals(user.getApartment().getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("You don't have access to this recipe");
            }

            recipeService.deleteRecipe(id);
            return ResponseEntity.ok("Recipe deleted successfully");

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error deleting recipe: " + e.getMessage());
        }
    }
}
