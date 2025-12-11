package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Home screen activity that displays role-specific navigation options.
 * Loads different layouts and features based on user role (ROOMMATE, RA, or MANAGER).
 */
public class HomeScreen extends AppCompatActivity {

    private TextView tvText;
    private Button btnProfile;
    
    // Roommate buttons
    private Button btnGrocery;
    private Button btnChores;
    private Button btnMaintenance;
    private Button btnRoomChat;
    private Button btnCalendar;
    private Button btnAssign;
    private Button btnBuildingEvents;
    private Button btnRecipes;
    private Button btnAnnouncementsRoommate;
    
    // RA buttons
    private Button btnAnnouncements;
    private Button btnChat;
    
    // Manager buttons
    private Button btnGroupManagement;
    private Button btnRoommateManagement;
    private Button btnRoomAvailability;
    
    private String userRole;
    private TokenManager tokenManager;

    /**
     * Initializes the home screen, verifies user session, and loads role-appropriate layout.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialize TokenManager to verify session
        tokenManager = new TokenManager(this);
        if (!tokenManager.isLoggedIn()) {
            // If not logged in, redirect to MainActivity
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }
        
        // Get user role from TokenManager
        userRole = tokenManager.getRole();
        if (userRole == null) {
            userRole = "ROOMMATE"; // Default to roommate if role is not set
        }
        
        // Fetch apartment number for roommates to check room assignment
        if (userRole.equalsIgnoreCase("ROOMMATE")) {
            tokenManager.fetchApartmentNumber(apartment -> {
                // Continue with UI setup after fetching apartment
                continueSetup();
            });
        } else {
            continueSetup();
        }
    }
    
    /**
     * Continues UI setup after apartment data is fetched (for roommates).
     */
    private void continueSetup() {
        // Load appropriate layout based on role
        loadLayoutForRole(userRole);
        
        // Initialize common elements
        tvText = findViewById(R.id.tvName);
        btnProfile = findViewById(R.id.btnProfile);
        
        // Get user data from intent
        String userName = getIntent().getStringExtra("NAME");
        if (userName == null || userName.isEmpty()) {
            userName = tokenManager.getName();
            if (userName == null || userName.isEmpty()) {
                userName = "User"; // Default fallback
            }
        }
        tvText.setText("Welcome, " + userName + "!");
        
        // Setup UI based on role
        setupUIForRole(userRole);
    }
    
    /**
     * Loads the appropriate XML layout based on the user's role.
     *
     * @param role the user's role (RA, MANAGER, or ROOMMATE)
     */
    private void loadLayoutForRole(String role) {
        switch (role.toUpperCase()) {
            case "RA":
            case "RESIDENT_ASSISTANT":
                setContentView(R.layout.activity_home_screen_ra);
                break;
            case "MANAGER":
            case "RESIDENT_MANAGER":
                setContentView(R.layout.activity_home_screen_manager);
                break;
            case "ROOMMATE":
            default:
                setContentView(R.layout.activity_home_screen);
                break;
        }
    }
    
    private void setupUIForRole(String role) {
        // Setup Profile button (common to all roles)
        btnProfile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeScreen.this, ProfileScreen.class);
                intent.putExtra("EMAIL", getIntent().getStringExtra("EMAIL"));
                startActivity(intent);
            }
        });
        
        switch (role.toUpperCase()) {
            case "RA":
            case "RESIDENT_ASSISTANT":
                setupRAButtons();
                break;
            case "MANAGER":
            case "RESIDENT_MANAGER":
                setupManagerButtons();
                break;
            case "ROOMMATE":
            default:
                setupRoommateButtons();
                break;
        }
    }
    
    private void setupRoommateButtons() {
        btnGrocery = findViewById(R.id.btnGrocery);
        btnChores = findViewById(R.id.btnChores);
        btnMaintenance = findViewById(R.id.btnMaintenance);
        btnRoomChat = findViewById(R.id.btnChat);
        btnCalendar = findViewById(R.id.btnCalendar);
        btnRecipes = findViewById(R.id.btnRecipes);
        btnAnnouncementsRoommate = findViewById(R.id.btnAnnouncementRoom);
        Button btnLostAndFound = findViewById(R.id.btnLostAndFound);
        Button btnIssues = findViewById(R.id.btnIssues);

        // Check if roommate has room assignment
        boolean hasRoom = tokenManager.hasRoomAssignment();
        //boolean hasRoom = true;
        
        if (!hasRoom) {
            // Disable all buttons except profile if no room assignment

            btnGrocery.setAlpha(0.5f);
            btnChores.setAlpha(0.5f);
            btnMaintenance.setAlpha(0.5f);
            btnRoomChat.setAlpha(0.5f);
            btnCalendar.setAlpha(0.5f);
            btnRecipes.setAlpha(0.5f);
            btnAnnouncementsRoommate.setAlpha(0.5f);
            btnIssues.setAlpha(0.5f);

            
            // Show toast message
            Toast.makeText(this, "You must be assigned to a room to access features. Please contact your RA.", Toast.LENGTH_LONG).show();
            
            // Set click listeners to show message
            View.OnClickListener disabledListener = v -> 
                Toast.makeText(HomeScreen.this, "You need to be assigned to a room first", Toast.LENGTH_SHORT).show();
            
            btnGrocery.setOnClickListener(disabledListener);
            btnChores.setOnClickListener(disabledListener);
            btnMaintenance.setOnClickListener(disabledListener);
            btnRoomChat.setOnClickListener(disabledListener);
            btnCalendar.setOnClickListener(disabledListener);
            btnRecipes.setOnClickListener(disabledListener);
            btnAnnouncementsRoommate.setOnClickListener(disabledListener);
            btnIssues.setOnClickListener(disabledListener);

            return;
        }
        
        // Set click listener for Grocery button
        btnGrocery.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeScreen.this, Grocery.class);
                startActivity(intent);
            }
        });
        
        // Set click listener for Chores button
        btnChores.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeScreen.this, ChoreScreen.class);
                startActivity(intent);
            }
        });
        
        // Set click listener for Maintenance button
        btnMaintenance.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeScreen.this, MaintenanceReq.class);
                intent.putExtra("EMAIL", getIntent().getStringExtra("EMAIL"));
                startActivity(intent);
            }
        });

        // Set click listener for Calendar button
        btnCalendar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeScreen.this, Calendar.class);
                startActivity(intent);
            }
        });

        // Set click listener for Chat button
        btnRoomChat.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeScreen.this, ChatInterface.class);
                startActivity(intent);
            }
        });
        btnRecipes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeScreen.this, Recipes.class);
                startActivity(intent);
            }
        });
        btnAnnouncementsRoommate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeScreen.this, AnnouncementsRoommates.class);
                startActivity(intent);
            }
        });

        // Lost and Found button
        btnLostAndFound.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeScreen.this, LostAndFoundList.class);
                startActivity(intent);
            }
        });

        // Issues button - opens Issues Hub
        btnIssues.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeScreen.this, IssuesHubActivity.class);
                startActivity(intent);
            }
        });

        // Community Board button
        Button btnCommunityBoard = findViewById(R.id.btnCommunityBoard);
        btnCommunityBoard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeScreen.this, CommunityBoardList.class);
                startActivity(intent);
            }
        });
    }
    
    private void setupRAButtons() {
        btnMaintenance = findViewById(R.id.btnMaintenance);
        btnAnnouncements = findViewById(R.id.btnAnnouncements);
        btnAssign = findViewById(R.id.btnAssign);
        btnChat = findViewById(R.id.btnRAchat);  // Changed from btnChat to btnRAchat to match the layout
        btnBuildingEvents = findViewById(R.id.btnBuildingEvents);
        Button btnLostAndFound = findViewById(R.id.btnLostAndFound);
        Button btnRAIssueBoard = findViewById(R.id.btnRAIssueBoard);
        Button btnCommunityBoard = findViewById(R.id.btnCommunityBoard);
        Button btnOnDuty = findViewById(R.id.btnOnDuty);

        // ...existing code...
        tokenManager.checkRAHasRooms(hasRooms -> {
            if (!hasRooms) {
                // Gray out all buttons except Profile
                btnMaintenance.setAlpha(0.5f);
                btnAnnouncements.setAlpha(0.5f);
                btnChat.setAlpha(0.5f);
                btnAssign.setAlpha(0.5f);
                btnBuildingEvents.setAlpha(0.5f);
                btnRAIssueBoard.setAlpha(0.5f);

                // Show toast message
                Toast.makeText(this, "You don't have any rooms assigned yet. Please contact your manager.", Toast.LENGTH_LONG).show();

                // Set click listeners to show message
                View.OnClickListener disabledListener = v ->
                    Toast.makeText(HomeScreen.this, "You need to have rooms assigned first", Toast.LENGTH_SHORT).show();

                btnAnnouncements.setOnClickListener(disabledListener);
                btnChat.setOnClickListener(disabledListener);
                btnAssign.setOnClickListener(disabledListener);
                btnBuildingEvents.setOnClickListener(disabledListener);
                btnRAIssueBoard.setOnClickListener(disabledListener);
            } else {
                // Enable buttons with normal functionality
                // Maintenance Management button
                btnMaintenance.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        // TODO: Navigate to RA Maintenance Management screen
                        Intent intent = new Intent(HomeScreen.this, RAMaintenance.class);
                        startActivity(intent);
                    }
                });

                // Announcements button
                btnAnnouncements.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        // TODO: Navigate to Announcements screen
                        Intent intent = new Intent(HomeScreen.this, AnnouncementsRA.class);
                        startActivity(intent);
                    }
                });

                // Assign Rooms and roommates button
                btnAssign.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(HomeScreen.this, RAManageRooms.class);
                        startActivity(intent);
                    }
                });

                // Chat button
                btnChat.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(HomeScreen.this, RAChatInterface.class);
                        startActivity(intent);
                    }
                });

                // On-Duty Support/Chat button
                btnBuildingEvents.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(HomeScreen.this, RAEvents.class);
                        startActivity(intent);
                    }
                });

                // Lost and Found button
                btnLostAndFound.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(HomeScreen.this, LostAndFoundList.class);
                        startActivity(intent);
                    }
                });

                // RA Issue Board button
                btnRAIssueBoard.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(HomeScreen.this, RAIssueBoardActivity.class);
                        startActivity(intent);
                    }
                });

                // Community Board button
                btnCommunityBoard.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(HomeScreen.this, CommunityBoardList.class);
                        startActivity(intent);
                    }
                });

                // On-Duty Management button
                btnOnDuty.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(HomeScreen.this, RAOnDutyToggleActivity.class);
                        startActivity(intent);
                    }
                });
            }
        });
    }

    private void setupManagerButtons() {
        btnGroupManagement = findViewById(R.id.btnGroupManagement);
        btnRoommateManagement = findViewById(R.id.btnRoommateManagement);
        btnAnnouncements = findViewById(R.id.btnAnnouncements);
        btnRoomAvailability = findViewById(R.id.btnRoomAvailability);
        Button btnLostAndFound = findViewById(R.id.btnLostAndFound);

        // Group & RA Management button
        btnGroupManagement.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // TODO: Navigate to Group & RA Management screen
                Toast.makeText(HomeScreen.this, "Group & RA Management - Coming Soon", Toast.LENGTH_SHORT).show();
            }
        });
        
        // Roommate Management button
        btnRoommateManagement.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // TODO: Navigate to Roommate Management screen
                Toast.makeText(HomeScreen.this, "Roommate Management - Coming Soon", Toast.LENGTH_SHORT).show();
            }
        });
        
        // Announcements button
        btnAnnouncements.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // TODO: Navigate to Announcements screen
                Toast.makeText(HomeScreen.this, "Announcements - Coming Soon", Toast.LENGTH_SHORT).show();
            }
        });
        
        // Room Availability button
        btnRoomAvailability.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // TODO: Navigate to Room Availability screen
                Toast.makeText(HomeScreen.this, "Room Availability - Coming Soon", Toast.LENGTH_SHORT).show();
            }
        });

        // Lost and Found button
        btnLostAndFound.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeScreen.this, LostAndFoundList.class);
                startActivity(intent);
            }
        });
    }
}
