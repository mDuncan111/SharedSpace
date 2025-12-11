package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import android.os.Handler;
import android.os.Looper;

// ...existing code...

/**
 * Activity for managing and generating recipe recommendations.
 * Allows users to generate AI-powered recipe suggestions based on preferences,
 * dietary restrictions, and available ingredients. Supports favoriting recipes.
 */
public class Recipes extends AppCompatActivity {
    private static final String TAG = "Recipes";
    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080/api/recipes";
    private static final long GENERATE_COOLDOWN = 15000; // 15 seconds

    private RecyclerView recyclerView;
    private RecipeAdapter adapter;
    private List<Map<String, Object>> recipeList;
    private RequestQueue requestQueue;
    private Button btnGenerateRecipes, btnViewFavorites, btnViewAll;
    private EditText etPreferences;
    private Spinner spDietaryRestrictions, spMealType, spDifficulty;
    private SeekBar sbPrepTime;
    private TextView tvPrepTime;
    private ProgressBar progressBar;
    private TokenManager tokenManager;
    private String userEmail;
    private String currentView = "all";
    private Handler cooldownHandler = new Handler(Looper.getMainLooper());
    private long lastGenerateTime = 0;

    /**
     * Initializes the recipes activity and sets up recipe generation and viewing features.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_recipes);

            // Initialize TokenManager to get user email
            tokenManager = new TokenManager(this);
            userEmail = tokenManager.getEmail();

            if (userEmail == null || userEmail.isEmpty()) {
                Log.w(TAG, "No user email found");
                Toast.makeText(this, "No user email found. Please log in again.", Toast.LENGTH_LONG).show();
                finish();
                return;
            }

            Log.d(TAG, "User email: " + userEmail);

            recyclerView = findViewById(R.id.recyclerViewRecipes);
            if (recyclerView == null) {
                Log.e(TAG, "RecyclerView not found in layout");
                return;
            }
            recyclerView.setLayoutManager(new LinearLayoutManager(this));

            btnGenerateRecipes = findViewById(R.id.btnGenerateRecipes);
            btnViewFavorites = findViewById(R.id.btnViewFavorites);
            btnViewAll = findViewById(R.id.btnViewAll);
            etPreferences = findViewById(R.id.etPreferences);
            spDietaryRestrictions = findViewById(R.id.spDietaryRestrictions);
            spMealType = findViewById(R.id.spMealType);
            spDifficulty = findViewById(R.id.spDifficulty);
            sbPrepTime = findViewById(R.id.sbPrepTime);
            tvPrepTime = findViewById(R.id.tvPrepTime);
            progressBar = findViewById(R.id.progressBar);

            if (btnGenerateRecipes == null || btnViewAll == null || btnViewFavorites == null) {
                Log.e(TAG, "One or more buttons not found in layout");
                return;
            }

            recipeList = new ArrayList<>();
            adapter = new RecipeAdapter(recipeList);
            recyclerView.setAdapter(adapter);

            requestQueue = Volley.newRequestQueue(this);

            // Setup spinners
            setupSpinners();

            // Setup SeekBar for prep time
            sbPrepTime.setMax(120);
            sbPrepTime.setProgress(30);
            tvPrepTime.setText(getString(R.string.max_prep_time_30));
            sbPrepTime.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    tvPrepTime.setText(String.format(getString(R.string.max_prep_time_format), progress));
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });

            // Button listeners
            btnGenerateRecipes.setOnClickListener(v -> generateRecipes());
            btnViewFavorites.setOnClickListener(v -> viewFavorites());
            btnViewAll.setOnClickListener(v -> viewAllRecipes());

            // Load all recipes by default
            viewAllRecipes();

            Log.d(TAG, "Recipes activity created successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate: " + e.getMessage(), e);
            Toast.makeText(this, "Error initializing recipes: " + e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
        }
    }

    /**
     * Starts the cooldown timer after generating recipes to prevent spam.
     */
    private void startGenerateCooldown() {
        lastGenerateTime = System.currentTimeMillis();
        updateGenerateCooldown();
    }

    /**
     * Updates the generate button state during cooldown period.
     */
    private void updateGenerateCooldown() {
        long elapsedTime = System.currentTimeMillis() - lastGenerateTime;
        long remainingTime = GENERATE_COOLDOWN - elapsedTime;

        if (remainingTime > 0) {
            int secondsRemaining = (int) (remainingTime / 2000) + 1;
            btnGenerateRecipes.setEnabled(false);
            btnGenerateRecipes.setText("Wait " + secondsRemaining + "s");
            progressBar.setVisibility(View.VISIBLE);
            cooldownHandler.postDelayed(this::updateGenerateCooldown, 600);
        } else {
            btnGenerateRecipes.setEnabled(true);
            btnGenerateRecipes.setText("Generate Recipes");
            progressBar.setVisibility(View.GONE);
        }
    }

    /**
     * Sets up the spinner dropdowns for dietary restrictions, meal types, and difficulty levels.
     */
    private void setupSpinners() {
        // Dietary Restrictions
        ArrayAdapter<CharSequence> dietaryAdapter = new ArrayAdapter<CharSequence>(this,
                android.R.layout.simple_spinner_item,
                getResources().getStringArray(R.array.dietary_restrictions)) {
            @Override
            public android.view.View getView(int position, android.view.View convertView, ViewGroup parent) {
                TextView v = (TextView) super.getView(position, convertView, parent);
                v.setTextColor(android.graphics.Color.WHITE);
                return v;
            }
        };
        dietaryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDietaryRestrictions.setAdapter(dietaryAdapter);

        // Meal Type
        ArrayAdapter<CharSequence> mealTypeAdapter = new ArrayAdapter<CharSequence>(this,
                android.R.layout.simple_spinner_item,
                getResources().getStringArray(R.array.meal_types)) {
            @Override
            public android.view.View getView(int position, android.view.View convertView, ViewGroup parent) {
                TextView v = (TextView) super.getView(position, convertView, parent);
                v.setTextColor(android.graphics.Color.WHITE);
                return v;
            }
        };
        mealTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMealType.setAdapter(mealTypeAdapter);

        // Difficulty
        ArrayAdapter<CharSequence> difficultyAdapter = new ArrayAdapter<CharSequence>(this,
                android.R.layout.simple_spinner_item,
                getResources().getStringArray(R.array.difficulty_levels)) {
            @Override
            public android.view.View getView(int position, android.view.View convertView, ViewGroup parent) {
                TextView v = (TextView) super.getView(position, convertView, parent);
                v.setTextColor(android.graphics.Color.WHITE);
                return v;
            }
        };
        difficultyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDifficulty.setAdapter(difficultyAdapter);
    }

    /**
     * Generates AI-powered recipe recommendations based on user preferences and filters.
     * Implements cooldown to prevent API spam.
     */
    private void generateRecipes() {
        String preferences = etPreferences.getText().toString().trim();
        if (preferences.isEmpty()) {
            Toast.makeText(this, "Please enter preferences", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnGenerateRecipes.setEnabled(false);
        currentView = "generated";

        // Start cooldown immediately
        startGenerateCooldown();

        String url = BASE_URL + "/generate?userEmail=" + userEmail;
        Log.d(TAG, "Generating recipes with preferences: " + preferences);

        // Create JSON body with all parameters
        JSONObject requestBody = new JSONObject();
        try {
            requestBody.put("preferences", preferences);
            requestBody.put("dietaryRestrictions", spDietaryRestrictions.getSelectedItem().toString());
            requestBody.put("mealType", spMealType.getSelectedItem().toString());
            requestBody.put("maxPrepTime", sbPrepTime.getProgress());
            requestBody.put("difficulty", spDifficulty.getSelectedItem().toString());
        } catch (JSONException e) {
            Log.e(TAG, "Error creating request body: " + e.getMessage());
            Toast.makeText(this, "Error preparing request", Toast.LENGTH_SHORT).show();
            progressBar.setVisibility(View.GONE);
            return;
        }

        com.android.volley.toolbox.StringRequest request = new com.android.volley.toolbox.StringRequest(
                Request.Method.POST, url,
                response -> {
                    try {
                        progressBar.setVisibility(View.GONE);
                        recipeList.clear();
                        JSONArray jsonArray = new JSONArray(response);
                        parseRecipes(jsonArray);
                        adapter.notifyDataSetChanged();
                        Log.d(TAG, "Recipes generated successfully: " + recipeList.size());
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing generated recipes: " + e.getMessage(), e);
                        Toast.makeText(Recipes.this, "Error processing recipes", Toast.LENGTH_SHORT).show();
                        progressBar.setVisibility(View.GONE);
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    String errorMsg = "Failed to generate recipes";
                    if (error.networkResponse != null) {
                        Log.e(TAG, "Network error: " + error.networkResponse.statusCode);
                        errorMsg += " (Status: " + error.networkResponse.statusCode + ")";
                        if (error.networkResponse.data != null) {
                            Log.e(TAG, "Error response: " + new String(error.networkResponse.data));
                        }
                    } else if (error.getMessage() != null) {
                        errorMsg = error.getMessage();
                    }
                }
        ) {
            @Override
            public byte[] getBody() {
                return requestBody.toString().getBytes();
            }

            @Override
            public String getBodyContentType() {
                return "application/json; charset=utf-8";
            }

            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                String token = tokenManager.getToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                }
                return headers;
            }
        };

        requestQueue.add(request);
    }

    /**
     * Fetches and displays all recipes from the backend API.
     */
    private void viewAllRecipes() {
        progressBar.setVisibility(View.VISIBLE);
        btnViewAll.setEnabled(false);
        currentView = "all";

        String url = BASE_URL + "?userEmail=" + userEmail;
        Log.d(TAG, "Fetching recipes from: " + url);

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET, url, null,
                response -> {
                    try {
                        progressBar.setVisibility(View.GONE);
                        btnViewAll.setEnabled(true);
                        recipeList.clear();
                        parseRecipes(response);
                        adapter.notifyDataSetChanged();

                        if (recipeList.isEmpty()) {
                            Log.i(TAG, "No recipes found");
                            Toast.makeText(Recipes.this, "No recipes available", Toast.LENGTH_SHORT).show();
                        } else {
                            Log.d(TAG, "Recipes loaded successfully: " + recipeList.size());
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing recipes response: " + e.getMessage(), e);
                        Toast.makeText(Recipes.this, "Error processing recipes", Toast.LENGTH_SHORT).show();
                        progressBar.setVisibility(View.GONE);
                        btnViewAll.setEnabled(true);
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    btnViewAll.setEnabled(true);
                    String errorMsg = "Failed to fetch recipes";
                    if (error.networkResponse != null) {
                        Log.e(TAG, "Network error: " + error.networkResponse.statusCode);
                        errorMsg += " (Status: " + error.networkResponse.statusCode + ")";
                        if (error.networkResponse.data != null) {
                            Log.e(TAG, "Error response: " + new String(error.networkResponse.data));
                        }
                    } else if (error.getMessage() != null) {
                        Log.e(TAG, "Error fetching all recipes: " + error.getMessage());
                        errorMsg = error.getMessage();
                    } else {
                        Log.e(TAG, "Unknown error fetching recipes");
                    }
                    Toast.makeText(Recipes.this, errorMsg, Toast.LENGTH_SHORT).show();
                }
        ) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                String token = tokenManager.getToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                    Log.d(TAG, "Authorization header added");
                } else {
                    Log.w(TAG, "No token available");
                }
                return headers;
            }
        };

        requestQueue.add(request);
    }

    /**
     * Fetches and displays only the user's favorited recipes.
     */
    private void viewFavorites() {
        progressBar.setVisibility(View.VISIBLE);
        btnViewFavorites.setEnabled(false);
        currentView = "favorites";

        String url = BASE_URL + "/favorites?userEmail=" + userEmail;
        Log.d(TAG, "Fetching favorites from: " + url);

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET, url, null,
                response -> {
                    try {
                        progressBar.setVisibility(View.GONE);
                        btnViewFavorites.setEnabled(true);
                        recipeList.clear();
                        parseRecipes(response);
                        adapter.notifyDataSetChanged();
                        Log.d(TAG, "Favorites loaded successfully: " + recipeList.size());
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing favorites response: " + e.getMessage(), e);
                        Toast.makeText(Recipes.this, "Error processing favorites", Toast.LENGTH_SHORT).show();
                        progressBar.setVisibility(View.GONE);
                        btnViewFavorites.setEnabled(true);
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    btnViewFavorites.setEnabled(true);
                    String errorMsg = "Failed to fetch favorites";
                    if (error.networkResponse != null) {
                        Log.e(TAG, "Network error: " + error.networkResponse.statusCode);
                        errorMsg += " (Status: " + error.networkResponse.statusCode + ")";
                    } else if (error.getMessage() != null) {
                        Log.e(TAG, "Error fetching favorites: " + error.getMessage());
                        errorMsg = error.getMessage();
                    }
                    Toast.makeText(Recipes.this, errorMsg, Toast.LENGTH_SHORT).show();
                }
        ) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                String token = tokenManager.getToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                }
                return headers;
            }
        };

        requestQueue.add(request);
    }

    /**
     * Parses a JSON array of recipes and adds them to the recipe list.
     *
     * @param response the JSON array containing recipe data from the API
     */
    private void parseRecipes(JSONArray response) {
        try {
            if (response == null) {
                Log.w(TAG, "Response is null");
                return;
            }

            Log.d(TAG, "Parsing " + response.length() + " recipes");

            for (int i = 0; i < response.length(); i++) {
                try {
                    JSONObject recipeObject = response.getJSONObject(i);

                    Map<String, Object> recipe = new HashMap<>();
                    recipe.put("id", recipeObject.optInt("id", 0));
                    recipe.put("name", recipeObject.optString("title", "Unknown Recipe"));
                    recipe.put("description", recipeObject.optString("description", ""));

                    // Convert ingredients array to formatted string
                    String ingredientsStr = formatArrayToString(recipeObject.optJSONArray("ingredients"));
                    recipe.put("ingredients", ingredientsStr);

                    // Convert instructions array to formatted string
                    String instructionsStr = formatArrayToString(recipeObject.optJSONArray("instructions"));
                    recipe.put("instructions", instructionsStr);

                    recipe.put("prepTime", recipeObject.optInt("prepTimeMinutes", 0));
                    recipe.put("difficulty", recipeObject.optString("difficulty", "Unknown"));
                    recipe.put("isFavorite", recipeObject.optBoolean("isFavorite", false));

                    recipeList.add(recipe);
                } catch (Exception e) {
                    Log.e(TAG, "Error parsing recipe at index " + i + ": " + e.getMessage());
                }
            }
            Log.d(TAG, "Successfully parsed " + recipeList.size() + " recipes");
        } catch (Exception e) {
            Log.e(TAG, "Error parsing recipes: " + e.getMessage(), e);
        }
    }

    /**
     * Formats a JSON array into a bulleted string list.
     *
     * @param array the JSON array to format
     * @return formatted string with bullet points, or empty string if array is null/empty
     */
    private String formatArrayToString(JSONArray array) {
        if (array == null || array.length() == 0) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < array.length(); i++) {
            try {
                if (i > 0) {
                    sb.append("\n");
                }
                sb.append("• ").append(array.optString(i, ""));
            } catch (Exception e) {
                Log.e(TAG, "Error formatting array item: " + e.getMessage());
            }
        }
        return sb.toString();
    }

    /**
     * Toggles the favorite status of a recipe.
     *
     * @param recipeId the ID of the recipe to toggle
     * @param isFavorite true to add to favorites, false to remove
     */
    @SuppressWarnings("unused")
    private void toggleFavorite(int recipeId, boolean isFavorite) {
        String url = BASE_URL + "/" + recipeId + "/favorite?userEmail=" + userEmail;

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.PUT, url, null,
                response -> {
                    Log.d(TAG, "Favorite toggled successfully");
                    String message = isFavorite ? "Added to favorites" : "Removed from favorites";
                    Toast.makeText(Recipes.this, message, Toast.LENGTH_SHORT).show();
                },
                error -> {
                    Log.e(TAG, "Error toggling favorite: " + error.getMessage());
                    Toast.makeText(Recipes.this, "Failed to toggle favorite", Toast.LENGTH_SHORT).show();
                }
        ) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                headers.put("Authorization", "Bearer " + tokenManager.getToken());
                return headers;
            }
        };

        requestQueue.add(request);
    }

    /**
     * Shows a confirmation dialog before deleting a recipe.
     *
     * @param recipeId the ID of the recipe to delete
     */
    @SuppressWarnings("unused")
    private void deleteRecipe(int recipeId) {
        // Show confirmation dialog before deleting
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Delete Recipe")
                .setMessage("Are you sure you want to delete this recipe?")
                .setPositiveButton("Delete", (dialog, which) -> performDelete(recipeId))
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }

    /**
     * Performs the actual deletion of a recipe from both UI and backend.
     *
     * @param recipeId the ID of the recipe to delete
     */
    private void performDelete(int recipeId) {
        // Find and remove from list immediately for smooth UX
        int indexToRemove = -1;
        for (int i = 0; i < recipeList.size(); i++) {
            Map<String, Object> recipe = recipeList.get(i);
            if (((Integer) recipe.get("id")) == recipeId) {
                indexToRemove = i;
                break;
            }
        }

        if (indexToRemove != -1) {
            recipeList.remove(indexToRemove);
            adapter.notifyItemRemoved(indexToRemove);
            Toast.makeText(Recipes.this, "Recipe deleted", Toast.LENGTH_SHORT).show();
        }

        // Delete on backend
        String url = BASE_URL + "/" + recipeId + "?userEmail=" + userEmail;
        Log.d(TAG, "Deleting recipe from: " + url);

        com.android.volley.toolbox.StringRequest request = new com.android.volley.toolbox.StringRequest(
                Request.Method.DELETE, url,
                response -> {
                    Log.d(TAG, "Recipe deleted successfully from backend");
                    Log.d(TAG, "Response: " + response);
                },
                error -> {
                    Log.e(TAG, "Error deleting recipe: " + error.getMessage());
                    // Refresh to restore if delete failed
                    if (error.networkResponse != null) {
                        Log.e(TAG, "Network error: " + error.networkResponse.statusCode);
                        if (error.networkResponse.data != null) {
                            Log.e(TAG, "Error response: " + new String(error.networkResponse.data));
                        }
                    }
                    Toast.makeText(Recipes.this, "Failed to delete recipe on server", Toast.LENGTH_SHORT).show();
                    // Refresh the current view to restore the recipe
                    switch (currentView) {
                        case "all":
                            viewAllRecipes();
                            break;
                        case "favorites":
                            viewFavorites();
                            break;
                        case "generated":
                            generateRecipes();
                            break;
                    }
                }
        ) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                String token = tokenManager.getToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                    Log.d(TAG, "Authorization header added for delete");
                } else {
                    Log.w(TAG, "No token available for delete");
                }
                return headers;
            }
        };

        requestQueue.add(request);
    }

    /**
     * Displays a dialog showing full recipe details including ingredients and instructions.
     *
     * @param name the recipe name
     * @param ingredients the ingredients list
     * @param instructions the cooking instructions
     * @param prepTime preparation time in minutes
     * @param difficulty difficulty level
     */
    private void showRecipeDetails(String name, String ingredients, String instructions, int prepTime, String difficulty) {
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);

        // Create a scrollable text view for the recipe details
        TextView detailsView = new TextView(this);
        detailsView.setPadding(20, 20, 20, 20);
        detailsView.setTextSize(14);
        detailsView.setLineSpacing(1.5f, 1.5f);

        StringBuilder detailsText = new StringBuilder();
        detailsText.append("INGREDIENTS:\n");
        detailsText.append(ingredients != null && !ingredients.isEmpty() ? ingredients : "No ingredients");
        detailsText.append("\n\n");
        detailsText.append("INSTRUCTIONS:\n");
        detailsText.append(instructions != null && !instructions.isEmpty() ? instructions : "No instructions");
        detailsText.append("\n\n");
        detailsText.append("Prep Time: ").append(prepTime).append(" minutes\n");
        detailsText.append("Difficulty: ").append(difficulty);

        detailsView.setText(detailsText.toString());

        // Create a scroll view to wrap the text view
        android.widget.ScrollView scrollView = new android.widget.ScrollView(this);
        scrollView.addView(detailsView);

        builder.setTitle(name)
                .setView(scrollView)
                .setPositiveButton("Close", (dialog, which) -> dialog.dismiss())
                .show();
    }

    /**
     * Adapter for displaying recipes in a RecyclerView.
     * Handles recipe display, favoriting, and deletion.
     */
    private class RecipeAdapter extends RecyclerView.Adapter<RecipeViewHolder> {
        private final List<Map<String, Object>> items;

        /**
         * Constructs a RecipeAdapter.
         *
         * @param items the list of recipe items to display
         */
        public RecipeAdapter(List<Map<String, Object>> items) {
            this.items = items;
        }

        @Override
        @NonNull
        public RecipeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recipe, parent, false);
            return new RecipeViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecipeViewHolder holder, int position) {
            Map<String, Object> item = items.get(position);

            String name = (String) item.get("name");
            String description = (String) item.get("description");
            Object prepTimeObj = item.get("prepTime");
            int prepTime = prepTimeObj instanceof Integer ? (Integer) prepTimeObj : 0;
            String difficulty = (String) item.get("difficulty");
            Object isFavoriteObj = item.get("isFavorite");
            boolean isFavorite = isFavoriteObj instanceof Boolean ? (Boolean) isFavoriteObj : false;
            Object idObj = item.get("id");
            int recipeId = idObj instanceof Integer ? (Integer) idObj : 0;

            holder.tvRecipeName.setText(name);
            holder.tvRecipeDescription.setText(description != null && !description.isEmpty() ? description : "No description");
            holder.tvRecipePrepTime.setText(String.format("Prep Time: %d min", prepTime));
            holder.tvRecipeDifficulty.setText(String.format("Difficulty: %s", difficulty));

            holder.cbFavorite.setOnCheckedChangeListener(null);
            holder.cbFavorite.setChecked(isFavorite);

            holder.cbFavorite.setOnCheckedChangeListener((buttonView, isChecked) -> {
                item.put("isFavorite", isChecked);
                toggleFavorite(recipeId, isChecked);
            });

            holder.btnViewDetails.setOnClickListener(v -> {
                String ingredients = (String) item.get("ingredients");
                String instructions = (String) item.get("instructions");
                showRecipeDetails(name, ingredients, instructions, prepTime, difficulty);
            });

            holder.btnDelete.setOnClickListener(v -> {
                deleteRecipe(recipeId);
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    /**
     * ViewHolder for recipe items in the RecyclerView.
     */
    private static class RecipeViewHolder extends RecyclerView.ViewHolder {
        TextView tvRecipeName, tvRecipeDescription, tvRecipePrepTime, tvRecipeDifficulty;
        CheckBox cbFavorite;
        Button btnViewDetails, btnDelete;

        /**
         * Constructs a RecipeViewHolder and initializes view references.
         *
         * @param itemView the item view
         */
        public RecipeViewHolder(View itemView) {
            super(itemView);
            tvRecipeName = itemView.findViewById(R.id.tvRecipeName);
            tvRecipeDescription = itemView.findViewById(R.id.tvRecipeDescription);
            tvRecipePrepTime = itemView.findViewById(R.id.tvRecipePrepTime);
            tvRecipeDifficulty = itemView.findViewById(R.id.tvRecipeDifficulty);
            cbFavorite = itemView.findViewById(R.id.cbFavorite);
            btnViewDetails = itemView.findViewById(R.id.btnViewDetails);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}

