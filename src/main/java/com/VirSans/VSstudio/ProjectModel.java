package com.VirSans.VSstudio;

import java.io.File;

public class ProjectModel {
    private final String name;
    private final File projectDir;

    public ProjectModel(String name, File projectDir) {
        this.name = name;
        this.projectDir = projectDir;
    }

    public String getName() {
        return name;
    }

    public File getProjectDir() {
        return projectDir;
    }
}