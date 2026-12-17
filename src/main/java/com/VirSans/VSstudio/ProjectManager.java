package com.VirSans.VSstudio;

import android.content.Context;
import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

public class ProjectManager {

    private final File projectsRootDir;

    public ProjectManager(Context context) {
        // Saves inside app-specific files directory: /data/user/0/com.VirSans.VSstudio/files/projects
        this.projectsRootDir = new File(context.getFilesDir(), "projects");
        if (!projectsRootDir.exists()) {
            projectsRootDir.mkdirs();
        }
    }

    // Creates a new project structure
    public boolean createProject(String projectName) {
        File projectDir = new File(projectsRootDir, projectName);
        if (projectDir.exists()) {
            return false; // Project already exists
        }

        if (projectDir.mkdirs()) {
            // Subdirectories for game engine resources
            new File(projectDir, "scenes").mkdirs();
            new File(projectDir, "assets").mkdirs();
            new File(projectDir, "scripts").mkdirs();

            // Create initial project manifest
            File configFile = new File(projectDir, "project.json");
            try (FileWriter writer = new FileWriter(configFile)) {
                JSONObject json = new JSONObject();
                json.put("name", projectName);
                json.put("version", "1.0");
                json.put("engineVersion", "0.1");
                writer.write(json.toString(4));
                return true;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    // Scans local folder for existing projects
    public List<ProjectModel> getSavedProjects() {
        List<ProjectModel> projects = new ArrayList<>();
        File[] files = projectsRootDir.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory() && new File(file, "project.json").exists()) {
                    projects.add(new ProjectModel(file.getName(), file));
                }
            }
        }
        return projects;
    }

    // Recursively deletes a project folder and all its contents
    public boolean deleteProject(String projectName) {
        File projectDir = new File(projectsRootDir, projectName);
        return deleteRecursive(projectDir);
    }

    private boolean deleteRecursive(File fileOrDir) {
        if (fileOrDir != null && fileOrDir.isDirectory()) {
            File[] children = fileOrDir.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        return fileOrDir != null && fileOrDir.delete();
    }
	    // Saves scene data to project's scenes/main.json
    public boolean saveScene(String projectName, String sceneJson) {
        File projectDir = new File(projectsRootDir, projectName);
        File scenesDir = new File(projectDir, "scenes");
        if (!scenesDir.exists()) {
            scenesDir.mkdirs();
        }

        File sceneFile = new File(scenesDir, "main.json");
        try (FileWriter writer = new FileWriter(sceneFile)) {
            writer.write(sceneJson);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // Loads scene data from project's scenes/main.json
    public String loadScene(String projectName) {
        File projectDir = new File(projectsRootDir, projectName);
        File sceneFile = new File(new File(projectDir, "scenes"), "main.json");

        if (!sceneFile.exists()) {
            return null;
        }

        try (java.util.Scanner scanner = new java.util.Scanner(sceneFile)) {
            StringBuilder builder = new StringBuilder();
            while (scanner.hasNextLine()) {
                builder.append(scanner.nextLine());
            }
            return builder.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
