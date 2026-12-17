package com.VirSans.VSstudio;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ProjectManager projectManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        projectManager = new ProjectManager(this);

        Button btnNewProject = findViewById(R.id.btnNewProject);
        Button btnOpenProject = findViewById(R.id.btnOpenProject);
        Button btnSettings = findViewById(R.id.btnSettings);

        btnNewProject.setOnClickListener(v -> showNewProjectDialog());
        btnOpenProject.setOnClickListener(v -> showOpenProjectDialog());
        btnSettings.setOnClickListener(v -> 
            Toast.makeText(this, "Settings clicked", Toast.LENGTH_SHORT).show()
        );
    }

    private void showNewProjectDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Create New Project");

        final EditText input = new EditText(this);
        input.setHint("Project Name (e.g. MyGame)");
        builder.setView(input);

        builder.setPositiveButton("Create", (dialog, which) -> {
            String projectName = input.getText().toString().trim();
            if (!projectName.isEmpty()) {
                boolean success = projectManager.createProject(projectName);
                if (success) {
                    Toast.makeText(this, "Project created!", Toast.LENGTH_SHORT).show();
                    openEditor(projectName);
                } else {
                    Toast.makeText(this, "Project creation failed or already exists.", Toast.LENGTH_SHORT).show();
                }
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void showOpenProjectDialog() {
        List<ProjectModel> projects = projectManager.getSavedProjects();
        if (projects.isEmpty()) {
            Toast.makeText(this, "No saved projects found.", Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Saved Projects");

        ListView listView = new ListView(this);
        AlertDialog dialog = builder.setView(listView).setNegativeButton("Close", null).create();

        ProjectAdapter adapter = new ProjectAdapter(this, projects, new ProjectAdapter.OnProjectActionListener() {
            @Override
            public void onOpenProject(ProjectModel project) {
                dialog.dismiss();
                openEditor(project.getName());
            }

            @Override
            public void onDeleteProjectRequested(ProjectModel project) {
                dialog.dismiss();
                showDeleteWarningDialog(project);
            }
        });

        listView.setAdapter(adapter);
        dialog.show();
    }

    private void showDeleteWarningDialog(ProjectModel project) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Delete Project");
        builder.setMessage("Warning: Are you sure you want to permanently delete '" + project.getName() + "'?\n\nThis action cannot be undone.");

        builder.setPositiveButton("Delete (3s)", (dialog, which) -> {
            boolean deleted = projectManager.deleteProject(project.getName());
            if (deleted) {
                Toast.makeText(this, "Project deleted.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Failed to delete project.", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        AlertDialog alertDialog = builder.create();
        alertDialog.show();

        // Get the positive delete button & disable it initially
        Button deleteButton = alertDialog.getButton(AlertDialog.BUTTON_POSITIVE);
        deleteButton.setEnabled(false);
        deleteButton.setTextColor(Color.GRAY);

        // 3-second countdown timer before enabling delete button
        new CountDownTimer(3000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int secondsRemaining = (int) (millisUntilFinished / 1000) + 1;
                deleteButton.setText("Delete (" + secondsRemaining + "s)");
            }

            @Override
            public void onFinish() {
                deleteButton.setText("Delete");
                deleteButton.setEnabled(true);
                deleteButton.setTextColor(Color.RED);
            }
        }.start();
    }

    private void openEditor(String projectName) {
        Intent intent = new Intent(this, EditorActivity.class);
        intent.putExtra("PROJECT_NAME", projectName);
        startActivity(intent);
    }
}