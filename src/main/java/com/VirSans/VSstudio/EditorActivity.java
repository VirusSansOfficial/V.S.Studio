package com.VirSans.VSstudio;

import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

public class EditorActivity extends AppCompatActivity {

    private MyGLSurfaceView glSurfaceView;
    private Scene currentScene;
    private ProjectManager projectManager;
    private String projectName;

    private String playModeSnapshotJson = null; // Snapshot of scene right before Play mode

    private GameObject selectedObject = null;
    private int objectCounter = 1;

    private static final float MOVE_SPEED = 0.5f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editor);

        projectName = getIntent().getStringExtra("PROJECT_NAME");
        if (projectName == null) projectName = "Untitled";

        TextView title = findViewById(R.id.textEditorTitle);
        title.setText("V.S.Studio - " + projectName);

        projectManager = new ProjectManager(this);
        currentScene = new Scene();

        // Load existing scene data if available
        String savedSceneJson = projectManager.loadScene(projectName);
        if (savedSceneJson != null && !savedSceneJson.trim().isEmpty()) {
            currentScene.loadFromJsonString(savedSceneJson);
            objectCounter = currentScene.getGameObjects().size();
        } else {
            currentScene.addObject(new GameObject("Cube 1", GameObject.ObjectType.CUBE));
        }

        glSurfaceView = findViewById(R.id.glViewport);
        glSurfaceView.setScene(currentScene);

        Button btnAdd = findViewById(R.id.btnAddObject);
        Button btnHierarchy = findViewById(R.id.btnHierarchy);
        Button btnSave = findViewById(R.id.btnSave);
        Button btnPlay = findViewById(R.id.btnPlay);
        Button btnInspector = findViewById(R.id.btnInspector);

        btnAdd.setOnClickListener(v -> showAddObjectDialog());
        btnHierarchy.setOnClickListener(v -> showHierarchyDialog());
        btnSave.setOnClickListener(v -> saveProject());
        btnInspector.setOnClickListener(v -> showInspectorDialog());

        // Play / Stop Engine Runtime Toggle with Snapshot Restore
        btnPlay.setOnClickListener(v -> {
            boolean currentlyPlaying = currentScene.isPlaying();
            if (!currentlyPlaying) {
                // Take pre-play memory snapshot
                playModeSnapshotJson = currentScene.toJsonString();
                currentScene.setPlaying(true);

                btnPlay.setText("⏹ Stop");
                btnPlay.setTextColor(Color.RED);
                Toast.makeText(this, "Game Engine Playing!", Toast.LENGTH_SHORT).show();
            } else {
                // Stop physics and restore pre-play snapshot
                currentScene.setPlaying(false);
                if (playModeSnapshotJson != null) {
                    currentScene.loadFromJsonString(playModeSnapshotJson);
                }
                btnPlay.setText("▶ Play");
                btnPlay.setTextColor(Color.parseColor("#00E676"));
                Toast.makeText(this, "Game Engine Stopped (Restored).", Toast.LENGTH_SHORT).show();
            }
        });

        // Directional Navigation Buttons
        findViewById(R.id.btnCamForward).setOnClickListener(v -> glSurfaceView.moveCamera(0, 0, -MOVE_SPEED));
        findViewById(R.id.btnCamBack).setOnClickListener(v -> glSurfaceView.moveCamera(0, 0, MOVE_SPEED));
        findViewById(R.id.btnCamLeft).setOnClickListener(v -> glSurfaceView.moveCamera(-MOVE_SPEED, 0, 0));
        findViewById(R.id.btnCamRight).setOnClickListener(v -> glSurfaceView.moveCamera(MOVE_SPEED, 0, 0));
        findViewById(R.id.btnCamUp).setOnClickListener(v -> glSurfaceView.moveCamera(0, MOVE_SPEED, 0));
        findViewById(R.id.btnCamDown).setOnClickListener(v -> glSurfaceView.moveCamera(0, -MOVE_SPEED, 0));
    }

    private void saveProject() {
        if (projectName != null) {
            boolean success = projectManager.saveScene(projectName, currentScene.toJsonString());
            if (success) {
                Toast.makeText(this, "Project saved successfully!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Failed to save project.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showAddObjectDialog() {
        String[] options = {"3D Cube"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add Object to Scene");
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                objectCounter++;
                GameObject cube = new GameObject("Cube " + objectCounter, GameObject.ObjectType.CUBE);
                cube.getTransform().posX = (objectCounter - 1) * 1.5f;
                currentScene.addObject(cube);
                selectObject(cube);
                Toast.makeText(this, "Added & Selected " + cube.getName(), Toast.LENGTH_SHORT).show();
            }
        });
        builder.show();
    }

    private void showHierarchyDialog() {
        List<GameObject> objects = currentScene.getGameObjects();
        if (objects.isEmpty()) {
            Toast.makeText(this, "No objects in scene.", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] names = new String[objects.size()];
        for (int i = 0; i < objects.size(); i++) {
            GameObject obj = objects.get(i);
            names[i] = obj.getName() + (obj == selectedObject ? " (Selected)" : "");
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Scene Hierarchy (" + objects.size() + " Objects)");
        builder.setItems(names, (dialog, which) -> {
            GameObject obj = objects.get(which);
            selectObject(obj);
            Toast.makeText(this, "Focused on: " + obj.getName(), Toast.LENGTH_SHORT).show();
        });
        builder.setPositiveButton("Close", null);
        builder.show();
    }

private void showInspectorDialog() {
        if (selectedObject == null) {
            Toast.makeText(this, "No object selected! Select an object first.", Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Inspector: " + selectedObject.getName());

        ScrollView scrollView = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 16, 32, 16);

        Transform t = selectedObject.getTransform();
        RigidBody3D rb = selectedObject.getRigidBody3D();

        // --- Name Input ---
        TextView lblName = new TextView(this);
        lblName.setText("Object Name:");
        EditText editName = new EditText(this);
        editName.setText(selectedObject.getName());
        layout.addView(lblName);
        layout.addView(editName);

        // --- Physics Body Type Dropdown ---
        TextView lblPhysics = new TextView(this);
        lblPhysics.setText("\nPhysics Body Type:");
        lblPhysics.setTypeface(null, android.graphics.Typeface.BOLD);
        layout.addView(lblPhysics);

        android.widget.Spinner spinnerBodyType = new android.widget.Spinner(this);
        String[] bodyTypes = {"DYNAMIC (Affected by Gravity)", "STATIC (Anchored / Solid)", "DISABLED (No Physics)"};
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, bodyTypes);
        spinnerBodyType.setAdapter(adapter);

        if (rb != null) {
            if (rb.bodyType == RigidBody3D.BodyType.DYNAMIC) spinnerBodyType.setSelection(0);
            else if (rb.bodyType == RigidBody3D.BodyType.STATIC) spinnerBodyType.setSelection(1);
            else spinnerBodyType.setSelection(2);
        }
        layout.addView(spinnerBodyType);

        // --- Position Inputs (X, Y, Z) ---
        TextView lblPos = new TextView(this);
        lblPos.setText("\nPosition (X, Y, Z):");
        lblPos.setTypeface(null, android.graphics.Typeface.BOLD);
        layout.addView(lblPos);

        EditText editPosX = createNumericInput("X", t.posX);
        EditText editPosY = createNumericInput("Y", t.posY);
        EditText editPosZ = createNumericInput("Z", t.posZ);
        layout.addView(editPosX);
        layout.addView(editPosY);
        layout.addView(editPosZ);

        // --- Rotation Inputs (X, Y, Z) ---
        TextView lblRot = new TextView(this);
        lblRot.setText("\nRotation (X, Y, Z degrees):");
        lblRot.setTypeface(null, android.graphics.Typeface.BOLD);
        layout.addView(lblRot);

        EditText editRotX = createNumericInput("Rot X", t.rotX);
        EditText editRotY = createNumericInput("Rot Y", t.rotY);
        EditText editRotZ = createNumericInput("Rot Z", t.rotZ);
        layout.addView(editRotX);
        layout.addView(editRotY);
        layout.addView(editRotZ);

        // --- Scale Inputs (X, Y, Z) ---
        TextView lblScale = new TextView(this);
        lblScale.setText("\nScale (X, Y, Z):");
        lblScale.setTypeface(null, android.graphics.Typeface.BOLD);
        layout.addView(lblScale);

        EditText editScaleX = createNumericInput("X", t.scaleX);
        EditText editScaleY = createNumericInput("Y", t.scaleY);
        EditText editScaleZ = createNumericInput("Z", t.scaleZ);
        layout.addView(editScaleX);
        layout.addView(editScaleY);
        layout.addView(editScaleZ);

        scrollView.addView(layout);
        builder.setView(scrollView);

        builder.setPositiveButton("Apply", (dialog, which) -> {
            selectedObject.setName(editName.getText().toString());

            if (rb != null) {
                int selectedIndex = spinnerBodyType.getSelectedItemPosition();
                if (selectedIndex == 0) rb.bodyType = RigidBody3D.BodyType.DYNAMIC;
                else if (selectedIndex == 1) rb.bodyType = RigidBody3D.BodyType.STATIC;
                else rb.bodyType = RigidBody3D.BodyType.DISABLED;
            }

            t.posX = parseFloatSafe(editPosX.getText().toString(), t.posX);
            t.posY = parseFloatSafe(editPosY.getText().toString(), t.posY);
            t.posZ = parseFloatSafe(editPosZ.getText().toString(), t.posZ);

            t.rotX = parseFloatSafe(editRotX.getText().toString(), t.rotX);
            t.rotY = parseFloatSafe(editRotY.getText().toString(), t.rotY);
            t.rotZ = parseFloatSafe(editRotZ.getText().toString(), t.rotZ);

            t.scaleX = parseFloatSafe(editScaleX.getText().toString(), t.scaleX);
            t.scaleY = parseFloatSafe(editScaleY.getText().toString(), t.scaleY);
            t.scaleZ = parseFloatSafe(editScaleZ.getText().toString(), t.scaleZ);

            if (rb != null) {
                rb.position.set(t.posX, t.posY, t.posZ);
                rb.orientation = Quaternion.fromEuler(t.rotX, t.rotY, t.rotZ);
            }

            glSurfaceView.focusOnPosition(t.posX, t.posY, t.posZ);
            Toast.makeText(this, "Inspector properties updated!", Toast.LENGTH_SHORT).show();
        });

        builder.setNeutralButton("Delete Object", (dialog, which) -> {
            currentScene.removeObject(selectedObject);
            Toast.makeText(this, selectedObject.getName() + " deleted.", Toast.LENGTH_SHORT).show();
            selectedObject = null;
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }
	
    private EditText createNumericInput(String label, float initialValue) {
        EditText input = new EditText(this);
        input.setHint(label + " value");
        input.setText(String.valueOf(initialValue));
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        return input;
    }

    private float parseFloatSafe(String text, float defaultValue) {
        try {
            return Float.parseFloat(text);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private void selectObject(GameObject object) {
        for (GameObject obj : currentScene.getGameObjects()) {
            obj.setSelected(false);
        }

        selectedObject = object;
        if (selectedObject != null) {
            selectedObject.setSelected(true);
            Transform t = selectedObject.getTransform();
            glSurfaceView.focusOnPosition(t.posX, t.posY, t.posZ);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveProject();
        if (glSurfaceView != null) glSurfaceView.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (glSurfaceView != null) glSurfaceView.onResume();
    }
}